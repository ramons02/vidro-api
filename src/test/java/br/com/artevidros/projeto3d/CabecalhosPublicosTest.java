package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T013): sem cache, sem indexação, sem referência e sem cookie. FR-013. */
class CabecalhosPublicosTest extends Projeto3dTesteBase {

    private static void conferir(MvcResult r) {
        assertThat(r.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(r.getResponse().getHeader("X-Robots-Tag")).isEqualTo("noindex");
        assertThat(r.getResponse().getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(r.getResponse().getHeaders("Set-Cookie")).isEmpty();
        assertThat(r.getResponse().getCookies()).isEmpty();
    }

    @Test
    void respostaDe200TemOsCabecalhos() throws Exception {
        long id = orcamentoMisto();
        link(id);
        MvcResult r = publico(tokenVigente(id));
        assertThat(status(r)).isEqualTo(200);
        conferir(r);
    }

    @Test
    void respostaDe404TemOsCabecalhos() throws Exception {
        MvcResult r = publico("C".repeat(43));
        assertThat(status(r)).isEqualTo(404);
        conferir(r);
    }
}
