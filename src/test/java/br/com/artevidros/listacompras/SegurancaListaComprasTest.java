package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-26: rotas só do Administrador; sem sessão 401 e sessão restrita 403. FR-014. */
class SegurancaListaComprasTest extends ListaComprasTesteBase {

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        long id = aprovadoPadrao();
        MockHttpServletRequestBuilder[] rotas = {get("/api/lista-compras/orcamento/" + id),
                get("/api/lista-compras/orcamento/" + id + "/excel")};
        for (MockHttpServletRequestBuilder r : rotas) {
            assertThat(status(mvc.perform(r).andReturn())).isEqualTo(401);
        }
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder r : rotas) {
            assertThat(status(mvc.perform(r.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
    }
}
