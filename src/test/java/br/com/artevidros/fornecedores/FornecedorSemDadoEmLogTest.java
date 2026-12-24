package br.com.artevidros.fornecedores;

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

/** HU-21 (T012 e T013): telefone e WhatsApp só com dígitos e fora dos registros; rotas só do Administrador. FR-010, FR-012. */
@ExtendWith(OutputCaptureExtension.class)
class FornecedorSemDadoEmLogTest extends FornecedorTesteBase {

    @Test
    void contatosGravadosSoComDigitos() throws Exception {
        cadastrarBruto(corpo("Digitos", "(31) 3333-4444", "+55 (31) 90000-0000".substring(4), "[\"VIDRO\"]", null, "1"));
        assertThat(ler(jdbc.queryForObject("SELECT telefone_cif FROM fornecedores", String.class))).isEqualTo("3133334444");
        assertThat(ler(jdbc.queryForObject("SELECT whatsapp_cif FROM fornecedores", String.class))).isEqualTo("31900000000");
    }

    @Test
    void contatosENomesNaoApareceNosRegistros(CapturedOutput saida) throws Exception {
        long id = cadastrar("Fornecedor Sigiloso Zeta");
        cadastrarBruto(corpo("fornecedor sigiloso zeta", "(11) 97777-6666", null, "[\"VIDRO\"]", null, "1"));
        cadastrarBruto(corpo("Outro", "(11) 97777-6666", "11955554444", "[]", null, "1"));
        chamarJson(put("/api/fornecedores/" + id), corpo("Fornecedor Sigiloso Zeta", "(11) 97777-6666",
                "(11) 95555-4444", "[\"VIDRO\"]", null, "2"));
        chamar(get("/api/fornecedores").param("busca", "sigiloso"));
        chamar(patch("/api/fornecedores/" + id + "/inativar"));
        chamar(delete("/api/fornecedores/" + id));
        assertThat(saida.getAll()).doesNotContain("Sigiloso", "sigiloso", "97777", "95555", "3333-4444", "3133334444",
                "11955554444");
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403EmTodasAsRotas() throws Exception {
        var sem = mvc.perform(get("/api/fornecedores")).andReturn();
        assertThat(status(sem)).isEqualTo(401);
        assertThat(sem.getResponse().getHeader("Cache-Control")).contains("no-store");
        String restrito = tokenRestrito();
        MockHttpServletRequestBuilder[] rotas = {get("/api/fornecedores"), get("/api/fornecedores/1"),
                post("/api/fornecedores").contentType(MediaType.APPLICATION_JSON).content("{}"),
                put("/api/fornecedores/1").contentType(MediaType.APPLICATION_JSON).content("{}"),
                patch("/api/fornecedores/1/inativar"), patch("/api/fornecedores/1/reativar"),
                delete("/api/fornecedores/1"), patch("/api/fornecedores/1/toggle-status")};
        for (MockHttpServletRequestBuilder req : rotas) {
            var r = mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(status(r)).isEqualTo(403);
        }
    }
}
