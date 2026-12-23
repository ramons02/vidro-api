package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T007): reenvio da mesma chave não duplica. FR-010, SC-002, CA-4. */
class IdempotenciaTest extends SincronizacaoTesteBase {

    @Test
    void reenvioDevolveAMesmaRespostaSemDuplicar() throws Exception {
        String operacao = op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-5), null,
                dadosOrcamento("Porta"));
        JsonNode primeira = enviarUma(APARELHO_A, operacao);
        JsonNode segunda = enviarUma(APARELHO_A, operacao);

        assertThat(segunda).isEqualTo(primeira);
        assertThat(contar("orcamentos")).isEqualTo(1);
        assertThat(contar("sincronizacao_operacoes")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT last_value FROM orcamento_numero_seq", Long.class)).isEqualTo(1L);
    }

    @Test
    void reenvioDeEdicaoNaoSomaVersaoDeNovo() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-30), "Original").get("orcamentoId").asLong();
        String edicao = op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-5), null, dadosOrcamento("Editado"));
        JsonNode primeira = enviarUma(APARELHO_A, edicao);
        JsonNode segunda = enviarUma(APARELHO_A, edicao);
        assertThat(segunda).isEqualTo(primeira);
        assertThat(versaoDe(id)).isEqualTo(2);
    }

    @Test
    void rejeicaoTambemFicaGuardadaERepete() throws Exception {
        String operacao = op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, 987654L, 1, em(-5), null, dadosOrcamento("x"));
        JsonNode primeira = enviarUma(APARELHO_A, operacao);
        JsonNode segunda = enviarUma(APARELHO_A, operacao);
        assertThat(primeira.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(segunda).isEqualTo(primeira);
    }

    @Test
    void vinteOperacoesComRepeticaoParcialAplicamUmaVezCada() throws Exception {
        List<String> todas = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            todas.add(op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-30 + i), null,
                    dadosOrcamento("Obra " + i)));
        }
        // a rede caiu depois da 12ª: o aparelho reenvia o lote inteiro
        enviarLote(APARELHO_A, todas.subList(0, 12).toArray(new String[0]));
        JsonNode lote = enviarLote(APARELHO_A, todas.toArray(new String[0]));

        assertThat(lote).hasSize(20);
        lote.forEach(r -> assertThat(r.get("resultado").asString()).isEqualTo("APLICADA"));
        assertThat(contar("orcamentos")).isEqualTo(20);
        assertThat(contar("sincronizacao_operacoes")).isEqualTo(20);
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT numero) FROM orcamentos", Integer.class)).isEqualTo(20);
    }

    @Test
    void envioSimultaneoDaMesmaChaveAplicaUmaVez() throws Exception {
        String operacao = op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-5), null,
                dadosOrcamento("Simultâneo"));
        var pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<Integer>> tarefas = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                tarefas.add(pool.submit(() -> status(enviarBrutoLote(APARELHO_A, operacao))));
            }
            for (Future<Integer> t : tarefas) {
                assertThat(t.get()).isEqualTo(200);
            }
        } finally {
            pool.shutdown();
        }
        assertThat(contar("orcamentos")).isEqualTo(1);
        assertThat(contar("sincronizacao_operacoes")).isEqualTo(1);
    }
}
