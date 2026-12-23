package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T009): conflito em que a edição do aparelho é a mais recente. FR-013, CA (Cenário 6). */
class ConflitoMaisRecenteTest extends SincronizacaoTesteBase {

    @Test
    void edicaoMaisRecenteVenceComAviso() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-120), "Original").get("orcamentoId").asLong();
        salvarOnline(id, 1, "Versão do servidor");
        fixarEditadoEm(id, em(-30));

        JsonNode r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-10), null,
                dadosOrcamento("Versão do aparelho B")));

        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA_COM_AVISO");
        assertThat(r.get("mensagem").asString()).isEqualTo("Esta alteração substituiu uma mais antiga feita em outro aparelho.");
        assertThat(descricaoDe(id)).isEqualTo("Versão do aparelho B");
        assertThat(versaoDe(id)).isEqualTo(3);
    }

    @Test
    void semVersaoBaseTrataComoConflito() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-120), "Original").get("orcamentoId").asLong();
        fixarEditadoEm(id, em(-60));
        JsonNode r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, null, em(-5), null,
                dadosOrcamento("Sem versão base")));
        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA_COM_AVISO");
    }

    @Test
    void outroAparelhoRecebeOAvisoNaBaseIncremental() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-120), "Original").get("orcamentoId").asLong();
        fixarEditadoEm(id, em(-60));
        OffsetDateTime antes = OffsetDateTime.now().minusSeconds(5);
        enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 5, em(-5), null, dadosOrcamento("Do B")));

        JsonNode paraA = baseDesde(antes, APARELHO_A);
        JsonNode paraB = baseDesde(antes, APARELHO_B);
        assertThat(paraA.get("avisos")).hasSize(1);
        assertThat(paraA.get("avisos").get(0).get("orcamentoId").asLong()).isEqualTo(id);
        assertThat(paraA.get("avisos").get(0).get("mensagem").asString())
                .isEqualTo("Este orçamento foi alterado em outro aparelho.");
        assertThat(paraB.get("avisos")).isEmpty();
    }

    private JsonNode baseDesde(OffsetDateTime desde, UUID aparelho) throws Exception {
        return corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/sincronizacao/base").param("desde", desde.toString()).param("dispositivoId", aparelho.toString())))
                .get("dados");
    }
}
