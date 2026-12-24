package br.com.artevidros.clientes;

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

/** HU-05 (T012 e T013): sem dado pessoal nos registros, no-store e acesso só do Administrador. FR-014, FR-015, SC-004. */
@ExtendWith(OutputCaptureExtension.class)
class ClientesSemDadoPessoalEmLogTest extends ClienteTesteBase {

    @Test
    void nenhumDadoPessoalApareceNosRegistros(CapturedOutput saida) throws Exception {
        String corpoOk = corpo("Fulano Sigiloso", "31955554444", "sigiloso@exemplo.com.br", "Rua Secreta, 77", "Cidade Secreta");
        long id = corpo(chamarJson(post("/api/clientes"), corpoOk)).get("dados").get("id").asLong();
        chamarJson(post("/api/clientes"), corpo("Fulano Sigiloso", "123", "invalido", "Rua Secreta, 77", null));
        chamarJson(put("/api/clientes/" + id), corpoOk);
        chamarJson(post("/api/clientes/busca"), "{\"termo\":\"sigiloso\"}");
        chamar(get("/api/clientes?busca=sigiloso"));
        chamar(get("/api/clientes/" + id));
        chamar(post("/api/clientes/" + id + "/desativar"));
        chamar(delete("/api/clientes/" + id));
        assertThat(saida.getAll()).doesNotContain("Sigiloso", "sigiloso", "31955554444", "Rua Secreta", "Cidade Secreta");
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403ComNoStore() throws Exception {
        var sem = mvc.perform(get("/api/clientes")).andReturn();
        assertThat(status(sem)).isEqualTo(401);
        assertThat(sem.getResponse().getHeader("Cache-Control")).contains("no-store");
        String restrito = tokenRestrito();
        MockHttpServletRequestBuilder[] rotas = {get("/api/clientes"), get("/api/clientes/1"),
                post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"A\"}"),
                put("/api/clientes/1").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"A\"}"),
                post("/api/clientes/1/desativar"), post("/api/clientes/1/reativar"), delete("/api/clientes/1"),
                get("/api/clientes/1/historico"), patch("/api/clientes/1/toggle-status")};
        for (MockHttpServletRequestBuilder req : rotas) {
            var r = mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(status(r)).isEqualTo(403);
            assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        }
    }
}
