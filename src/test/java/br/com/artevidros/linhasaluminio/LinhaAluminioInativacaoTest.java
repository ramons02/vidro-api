package br.com.artevidros.linhasaluminio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-07 (T008 e T009): inativar, reativar, sem exclusão e proteção das rotas. FR-008, FR-011, CA-5, SC-005. */
class LinhaAluminioInativacaoTest extends LinhaTesteBase {

    @Test
    void toggleStatusInativaEReativaSemMexerNosValores() throws Exception {
        long id = cadastrar("Suprema 25", "38.00", "3.5", "4.0").get("id").asLong();
        MvcResult i = chamar(patch("/api/linhas-aluminio/" + id + "/toggle-status"));
        assertThat(status(i)).isEqualTo(200);
        assertThat(corpo(i).get("mensagem").asString()).isEqualTo("Linha inativada.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM linhas_aluminio WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(corpo(chamar(get("/api/linhas-aluminio").param("somenteAtivas", "true"))).get("dados")).isEmpty();
        MvcResult a = chamar(patch("/api/linhas-aluminio/" + id + "/toggle-status"));
        assertThat(corpo(a).get("mensagem").asString()).isEqualTo("Linha reativada.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM linhas_aluminio WHERE id = ?", Boolean.class, id)).isTrue();
        assertThat(corpo(chamar(get("/api/linhas-aluminio/" + id))).get("dados").get("precoMetro").asString()).isEqualTo("38.00");
        assertThat(status(chamar(patch("/api/linhas-aluminio/999999/toggle-status")))).isEqualTo(404);
    }

    @Test
    void deleteResponde405ENadaEApagado() throws Exception {
        long id = cadastrar("Suprema 25", "38", "3", "4").get("id").asLong();
        assertThat(status(chamar(delete("/api/linhas-aluminio/" + id)))).isEqualTo(405);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM linhas_aluminio", Integer.class)).isEqualTo(1);
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        assertThat(status(mvc.perform(get("/api/linhas-aluminio")).andReturn())).isEqualTo(401);
        String restrito = tokenRestrito();
        MockHttpServletRequestBuilder[] rotas = {get("/api/linhas-aluminio"), get("/api/linhas-aluminio/1"),
                post("/api/linhas-aluminio").contentType(MediaType.APPLICATION_JSON).content("{}"),
                put("/api/linhas-aluminio/1").contentType(MediaType.APPLICATION_JSON).content("{}"),
                patch("/api/linhas-aluminio/1/toggle-status")};
        for (MockHttpServletRequestBuilder req : rotas) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
    }
}
