package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T010): conflito em que o servidor é mais recente ou empata. FR-013, SC-003. */
class ConflitoServidorVenceTest extends SincronizacaoTesteBase {

    @Test
    void servidorMaisRecenteDescartaAEdicaoDoAparelho() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-120), "Original").get("orcamentoId").asLong();
        salvarOnline(id, 1, "Versão do servidor");
        fixarEditadoEm(id, em(-10));

        JsonNode r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-30), null,
                dadosOrcamento("Versão antiga do aparelho")));

        assertThat(r.get("resultado").asString()).isEqualTo("DESCARTADA_POR_CONFLITO");
        assertThat(r.get("mensagem").asString()).startsWith("Este orçamento foi alterado em outro aparelho;"
                + " foi mantida a alteração mais recente (").endsWith(").");
        assertThat(r.get("orcamento").get("descricao").asString()).isEqualTo("Versão do servidor");
        assertThat(descricaoDe(id)).isEqualTo("Versão do servidor");
        assertThat(versaoDe(id)).isEqualTo(2);
    }

    @Test
    void empateVaiParaOServidor() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-120), "Original").get("orcamentoId").asLong();
        salvarOnline(id, 1, "Versão do servidor");
        OffsetDateTime empate = em(-15);
        fixarEditadoEm(id, empate);

        JsonNode r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, empate, null,
                dadosOrcamento("Empate")));
        assertThat(r.get("resultado").asString()).isEqualTo("DESCARTADA_POR_CONFLITO");
        assertThat(descricaoDe(id)).isEqualTo("Versão do servidor");
    }

    @Test
    void descartadaNaoGravaNadaNoOrcamentoMasFicaRegistrada() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-120), "Original").get("orcamentoId").asLong();
        salvarOnline(id, 1, "Servidor");
        fixarEditadoEm(id, em(-5));
        UUID chave = UUID.randomUUID();
        enviarUma(APARELHO_B, op(chave, "EDITAR_ORCAMENTO", null, id, 1, em(-50), null, dadosOrcamento("Perdida")));
        assertThat(jdbc.queryForObject("SELECT resultado FROM sincronizacao_operacoes WHERE chave = ?", String.class, chave))
                .isEqualTo("DESCARTADA_POR_CONFLITO");
        assertThat(contar("orcamento_itens WHERE ativo = true")).isEqualTo(1);
    }
}
