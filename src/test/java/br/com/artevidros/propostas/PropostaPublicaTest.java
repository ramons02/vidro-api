package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-13 (T017): link público do PDF, sem login. FR-008, SC-004. */
class PropostaPublicaTest extends PropostaTesteBase {
    private static final String MSG = "Proposta não encontrada ou expirada.";

    private MvcResult publico(String token) throws Exception {
        return mvc.perform(get("/api/publico/propostas/" + token)).andReturn();
    }

    private void esperaUniforme(MvcResult r) throws Exception {
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG);
        assertThat(corpo(r).get("sucesso").asBoolean()).isFalse();
    }

    @Test
    void semLoginDevolveOPdfComCabecalhosDeSeguranca() throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        MvcResult r = publico(token);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Content-Disposition")).startsWith("inline");
        assertThat(r.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(r.getResponse().getHeader("X-Robots-Tag")).isEqualTo("noindex");
        assertThat(r.getResponse().getContentAsByteArray()).isEqualTo(Files.readAllBytes(arquivoDoPdf(id)));
        assertThat(textoDoPdf(r.getResponse().getContentAsByteArray())).doesNotContain("maria@exemplo.com.br", "98822");
    }

    @Test
    void tokenInexistenteRecebe404Uniforme() throws Exception {
        esperaUniforme(publico("A".repeat(43)));
        esperaUniforme(publico("curto"));
    }

    @Test
    void tokenExpiradoRecebe404Uniforme() throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        jdbc.update("UPDATE proposta_links SET expira_em = now() - interval '1 second' WHERE orcamento_id = ?", id);
        esperaUniforme(publico(token));
    }

    @Test
    void tokenRevogadoRecebe404Uniforme() throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        jdbc.update("UPDATE proposta_links SET revogado_em = now() WHERE orcamento_id = ?", id);
        esperaUniforme(publico(token));
    }

    @Test
    void corposDos404SaoIdenticos() throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        String inexistente = publico("B".repeat(43)).getResponse().getContentAsString();
        jdbc.update("UPDATE proposta_links SET revogado_em = now() WHERE orcamento_id = ?", id);
        assertThat(publico(token).getResponse().getContentAsString()).isEqualTo(inexistente);
    }

    @Test
    void tokensSaoDistintosEAleatorios() throws Exception {
        String a = token(enviar(orcamentoMisto()));
        String b = token(enviar(orcamentoMisto()));
        assertThat(a).isNotEqualTo(b).matches("[A-Za-z0-9_-]{43}");
    }
}
