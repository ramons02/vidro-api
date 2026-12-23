package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T014): numeração sequencial e idempotência por idLocal. FR-006, FR-009, SC-004, D5, D6. */
class NumeracaoIdempotenciaTest extends OrcamentoTesteBase {

    @Test
    void numerosSaoSequenciaisNoFormatoDeQuatroDigitos() throws Exception {
        JsonNode a = criarPadrao();
        JsonNode b = criarPadrao();
        assertThat(a.get("numeroFormatado").asString()).isEqualTo("#0001");
        assertThat(b.get("numeroFormatado").asString()).isEqualTo("#0002");
    }

    @Test
    void numeroNaoEReaproveitadoDepoisDeUmaFalha() throws Exception {
        criarPadrao();
        // uma criação recusada depois de gravar nada não consome número de forma reaproveitável
        criarBruto(corpoOrcamento(null, "x", null, umItem()));
        JsonNode b = criarPadrao();
        assertThat(b.get("numero").asInt()).isGreaterThanOrEqualTo(2);
        jdbc.update("DELETE FROM orcamento_itens");
        jdbc.update("DELETE FROM lancamentos_financeiros");
        jdbc.update("DELETE FROM orcamentos");
        JsonNode c = criarPadrao();
        assertThat(c.get("numero").asInt()).isGreaterThan(b.get("numero").asInt());
    }

    @Test
    void numeroComMaisDeQuatroDigitosNaoPerdeNada() throws Exception {
        jdbc.execute("ALTER SEQUENCE orcamento_numero_seq RESTART WITH 12345");
        assertThat(criarPadrao().get("numeroFormatado").asString()).isEqualTo("#12345");
    }

    @Test
    void mesmoIdLocalDevolveOExistenteSemDuplicar() throws Exception {
        String corpo = corpoPadrao();
        MvcResult primeira = criarBruto(corpo);
        MvcResult segunda = criarBruto(corpo);
        assertThat(status(primeira)).isEqualTo(201);
        assertThat(status(segunda)).isEqualTo(200);
        assertThat(corpo(segunda).get("mensagem").asString()).isEqualTo("Orçamento já sincronizado.");
        assertThat(corpo(segunda).get("dados").get("id").asLong()).isEqualTo(corpo(primeira).get("dados").get("id").asLong());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamentos", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_itens", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT last_value FROM orcamento_numero_seq", Long.class)).isEqualTo(1L);
    }

    @Test
    void idLocalDiferenteCriaOutroOrcamento() throws Exception {
        criarPadrao();
        criarPadrao();
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT id_local) FROM orcamentos", Integer.class)).isEqualTo(2);
    }

    @Test
    void semIdLocalOServidorGeraUm() throws Exception {
        String sem = corpoPadrao().replaceFirst("\"idLocal\":\"[^\"]+\",", "");
        JsonNode o = criar(sem);
        assertThat(UUID.fromString(o.get("idLocal").asString())).isNotNull();
    }

    @Test
    void reenvioSimultaneoNaoDuplica() throws Exception {
        String corpo = corpoPadrao();
        var pool = java.util.concurrent.Executors.newFixedThreadPool(4);
        try {
            var tarefas = new java.util.ArrayList<java.util.concurrent.Future<Integer>>();
            for (int i = 0; i < 4; i++) {
                tarefas.add(pool.submit(() -> status(criarBruto(corpo))));
            }
            for (var t : tarefas) {
                assertThat(t.get()).isIn(200, 201);
            }
        } finally {
            pool.shutdown();
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamentos", Integer.class)).isEqualTo(1);
    }
}
