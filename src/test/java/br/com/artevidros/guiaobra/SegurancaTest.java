package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-18 (T012): rotas só do Administrador. FR-010. */
class SegurancaTest extends GuiaObraTesteBase {

    private MockHttpServletRequestBuilder[] rotas(long id) {
        return new MockHttpServletRequestBuilder[] {get("/api/guia-obra/" + id),
                put("/api/guia-obra/" + id + "/etapas/1").contentType(MediaType.APPLICATION_JSON).content("{\"concluida\":true}"),
                post("/api/guia-obra/" + id + "/entrega").contentType(MediaType.APPLICATION_JSON).content("{}"),
                get("/api/guia-obra/" + id + "/entrega/assinatura")};
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        long id = comEsquadria();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(etapasIds(id)).isEmpty();
        assertThat(totalEntregas(id)).isZero();
    }
}
