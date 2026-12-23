package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-06 (T015 e T016): sem nome ou preço nos registros, no-store e acesso só do Administrador. FR-014. */
@ExtendWith(OutputCaptureExtension.class)
class MateriaisSemDadoEmLogTest extends MaterialTesteBase {

    @Test
    void nomesEPrecosNaoApareceNosRegistros(CapturedOutput saida) throws Exception {
        long id = cadastrar("Material Sigiloso Zeta", "VIDRO", "M2", "777.77").get("id").asLong();
        cadastrarBruto("material sigiloso zeta", "VIDRO", "M2", "777.77");
        cadastrarBruto("Outro", "VIDRO", "M2", "555.555");
        chamarJson(put("/api/materiais/" + id), corpo("Material Sigiloso Zeta", "VIDRO", "M2", "888.88"));
        chamar(get("/api/materiais").param("busca", "sigiloso"));
        chamar(post("/api/materiais/" + id + "/inativar"));
        chamar(delete("/api/materiais/" + id));
        assertThat(saida.getAll()).doesNotContain("Sigiloso", "sigiloso", "777.77", "888.88", "555.555");
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403ComNoStore() throws Exception {
        var sem = mvc.perform(get("/api/materiais")).andReturn();
        assertThat(status(sem)).isEqualTo(401);
        assertThat(sem.getResponse().getHeader("Cache-Control")).contains("no-store");
        String restrito = tokenRestrito();
        MockHttpServletRequestBuilder[] rotas = {get("/api/materiais"), get("/api/materiais/1"),
                post("/api/materiais").contentType(MediaType.APPLICATION_JSON).content("{}"),
                put("/api/materiais/1").contentType(MediaType.APPLICATION_JSON).content("{}"),
                post("/api/materiais/1/inativar"), post("/api/materiais/1/reativar"), delete("/api/materiais/1"),
                patch("/api/materiais/1/toggle-status")};
        for (MockHttpServletRequestBuilder req : rotas) {
            var r = mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(status(r)).isEqualTo(403);
            assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        }
    }
}
