package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MvcResult;

/** HU-13 (T019): rotas autenticadas exigem Administrador; token, telefone e nome não vão para o log. FR-013, SC-006. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaPropostaTest extends PropostaTesteBase {

    @Test
    void semTokenAsRotasAutenticadasRecebem401() throws Exception {
        long id = orcamentoMisto();
        assertThat(mvc.perform(get("/api/orcamentos/" + id + "/proposta")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(get("/api/orcamentos/" + id + "/proposta.pdf")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post("/api/orcamentos/" + id + "/enviar")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("RASCUNHO");
    }

    @Test
    void sessaoRestritaRecebe403() throws Exception {
        long id = orcamentoMisto();
        String restrito = tokenRestrito();
        for (var req : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[] {
                get("/api/orcamentos/" + id + "/proposta"), get("/api/orcamentos/" + id + "/proposta.pdf"),
                post("/api/orcamentos/" + id + "/enviar")}) {
            MvcResult r = mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(status(r)).isEqualTo(403);
        }
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("RASCUNHO");
    }

    @Test
    void tokenTelefoneENomeNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        pdfBruto(id);
        mvc.perform(get("/api/publico/propostas/" + token)).andReturn();
        mvc.perform(get("/api/publico/propostas/" + "Z".repeat(43))).andReturn();
        String log = saida.getAll();
        assertThat(log).doesNotContain(token).doesNotContain("Z".repeat(43));
        assertThat(log).doesNotContain("31988221010").doesNotContain("98822-1010").doesNotContain("Maria Fernandes");
    }

}
