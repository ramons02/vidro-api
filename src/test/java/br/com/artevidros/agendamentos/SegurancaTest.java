package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-20 (T015): rotas só do Administrador e nenhum dado do cliente em log. FR-011 e SC-005. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaTest extends AgendamentoTesteBase {

    private MockHttpServletRequestBuilder[] rotas(long id) {
        String json = "{}";
        return new MockHttpServletRequestBuilder[] {get("/api/agendamentos"), get("/api/agendamentos/proximos"),
                get("/api/agendamentos/" + id),
                post("/api/agendamentos").contentType(MediaType.APPLICATION_JSON).content(json),
                put("/api/agendamentos/" + id).contentType(MediaType.APPLICATION_JSON).content(json),
                post("/api/agendamentos/" + id + "/cancelar")};
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : rotas(id)) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(jdbc.queryForObject("SELECT situacao FROM agendamentos WHERE id = ?", String.class, id))
                .isEqualTo("AGENDADO");
    }

    @Test
    void naoExisteExclusaoNemAlternanciaHerdada() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        assertThat(status(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .delete("/api/agendamentos/" + id)))).isIn(404, 405);
        assertThat(status(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/api/agendamentos/" + id + "/toggle-status")))).isIn(404, 405);
        assertThat(jdbc.queryForObject("SELECT ativo FROM agendamentos WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void nomeEEnderecoDoClienteNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        long c = cadastrarCliente("Zuleica Quaresma");
        chamarJson(post("/api/agendamentos"),
                corpoAg("MEDICAO", c, null, "2026-12-24", "14:00", "Travessa Sigilosa, 77", null));
        chamarJson(post("/api/agendamentos"),
                corpoAg("MEDICAO", c, null, "2026-12-01", "14:00", "Travessa Sigilosa, 77", null));
        chamarJson(post("/api/agendamentos"), corpoAg("MEDICAO", c, null, "2026-12-24", "99:99", "Travessa Sigilosa, 77", null));
        listar("");
        proximos("");
        chamar(get("/api/agendamentos/987654"));
        assertThat(saida.getAll()).doesNotContain("Zuleica", "Quaresma", "Sigilosa");
    }
}
