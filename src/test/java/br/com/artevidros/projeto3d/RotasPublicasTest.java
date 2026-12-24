package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;

/** HU-28 (T019): só GET /api/publico/projeto-3d/{token} é público; o resto exige Administrador. FR-015. */
class RotasPublicasTest extends Projeto3dTesteBase {

    private int semLogin(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req).andReturn().getResponse().getStatus();
    }

    @Test
    void getComTokenValidoAbreSemSessao() throws Exception {
        long id = orcamentoMisto();
        link(id);
        assertThat(semLogin(get("/api/publico/projeto-3d/" + tokenVigente(id)))).isEqualTo(200);
    }

    @Test
    void outrosMetodosECaminhosDaAreaPublicaExigemSessao() throws Exception {
        String t = "A".repeat(43);
        assertThat(semLogin(post("/api/publico/projeto-3d/" + t))).isEqualTo(401);
        assertThat(semLogin(put("/api/publico/projeto-3d/" + t))).isEqualTo(401);
        assertThat(semLogin(delete("/api/publico/projeto-3d/" + t))).isEqualTo(401);
        assertThat(semLogin(get("/api/publico/projeto-3d/" + t + "/x"))).isEqualTo(401);
        assertThat(semLogin(get("/api/publico/projeto-3d"))).isEqualTo(401);
        assertThat(semLogin(post("/api/publico/projeto-3d/" + t + "/foto"))).isEqualTo(401);
        assertThat(semLogin(delete("/api/publico/projeto-3d/" + t + "/foto"))).isEqualTo(401);
        assertThat(semLogin(get("/api/publico/projeto-3d/" + t + "/foto/x"))).isEqualTo(401);
    }

    @Test
    void getDaFotoPublicaAbreSemSessaoE404UniformeComTokenInvalido() throws Exception {
        assertThat(semLogin(get("/api/publico/projeto-3d/" + "A".repeat(43) + "/foto"))).isEqualTo(404);
    }

    @Test
    void rotasAdministrativasExigemSessaoDeAdministrador() throws Exception {
        long id = orcamentoMisto();
        String base = "/api/orcamentos/" + id + "/projeto-3d";
        assertThat(semLogin(get(base))).isEqualTo(401);
        assertThat(semLogin(post(base + "/link"))).isEqualTo(401);
        assertThat(semLogin(get(base + "/qrcode"))).isEqualTo(401);
        assertThat(semLogin(post(base + "/desativar"))).isEqualTo(401);
        assertThat(semLogin(post(base + "/renovar"))).isEqualTo(401);
        assertThat(semLogin(get(base + "/foto"))).isEqualTo(401);
        assertThat(semLogin(delete(base + "/foto"))).isEqualTo(401);
        assertThat(semLogin(put(base + "/posicao"))).isEqualTo(401);

        String restrito = tokenRestrito();
        assertThat(mvc.perform(get(base).header("Authorization", "Bearer " + restrito)).andReturn().getResponse().getStatus())
                .isEqualTo(403);
        assertThat(mvc.perform(post(base + "/link").header("Authorization", "Bearer " + restrito)).andReturn().getResponse()
                .getStatus()).isEqualTo(403);
    }
}
