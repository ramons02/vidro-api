package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-22 (T015): as rotas da sincronização exigem Administrador. FR-024. */
class SegurancaSincronizacaoTest extends SincronizacaoTesteBase {

    private MockHttpServletRequestBuilder[] rotas() {
        return new MockHttpServletRequestBuilder[] {get("/api/sincronizacao/base"),
                get("/api/sincronizacao/base").param("desde", "2026-12-23T10:00:00-03:00"),
                post("/api/sincronizacao/operacoes").contentType(MediaType.APPLICATION_JSON)
                        .content(corpoLote(APARELHO_A))};
    }

    @Test
    void semTokenRecebe401() throws Exception {
        for (MockHttpServletRequestBuilder req : rotas()) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
    }

    @Test
    void sessaoRestritaATrocaDeSenhaRecebe403() throws Exception {
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : rotas()) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(contar("sincronizacao_operacoes")).isZero();
    }

    @Test
    void naoExisteRotaHerdadaDeExclusao() throws Exception {
        assertThat(status(chamar(delete("/api/sincronizacao/1")))).isIn(404, 405);
    }
}
