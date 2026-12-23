package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-27 (T013): só orçamento Aprovado gera contrato. FR-002. */
class ContratoStatusTest extends DocumentosTesteBase {
    private static final String MSG = "Contrato e recibo só podem ser gerados para orçamento aprovado.";

    @Test
    void rascunhoEEnviadoRecebem422() throws Exception {
        long rascunho = orcamentoMisto();
        MvcResult a = gerarContratoBruto(rascunho, "");
        assertThat(status(a)).isEqualTo(422);
        assertThat(corpo(a).get("mensagem").asString()).isEqualTo(MSG);
        MvcResult b = gerarContratoBruto(enviadoNaoAprovado(), "");
        assertThat(status(b)).isEqualTo(422);
        assertThat(corpo(b).get("mensagem").asString()).isEqualTo(MSG);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos", Integer.class)).isZero();
    }

    @Test
    void recusadoRecebe422() throws Exception {
        long id = enviadoNaoAprovado();
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/orcamentos/" + id + "/recusar"));
        assertThat(status(gerarContratoBruto(id, ""))).isEqualTo(422);
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        MvcResult r = gerarContratoBruto(999999L, "");
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void aprovadoGera201() throws Exception {
        assertThat(status(gerarContratoBruto(orcamentoId, ""))).isEqualTo(201);
    }
}
