package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-08 (T007 e T008), atualizado pela HU-09 (T010): a biblioteca não é alterável; PUT segue 405. */
class TipologiaSomenteLeituraTest extends TipologiaTesteBase {

    private long idBiblioteca() {
        return jdbc.queryForObject("SELECT id FROM tipologias WHERE nome = 'Maxim-ar'", Long.class);
    }

    @Test
    void put_responde_405_delete_da_biblioteca_responde_422_e_ela_nao_muda() throws Exception {
        long id = idBiblioteca();
        assertThat(status(chamarJson(put("/api/tipologias/" + id), "{\"nome\":\"Outro\"}"))).isEqualTo(405);
        assertThat(status(chamar(delete("/api/tipologias/" + id)))).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT nome FROM tipologias WHERE id = ?", String.class, id))
                .isEqualTo("Maxim-ar");
        assertThat(jdbc.queryForObject("SELECT ativo FROM tipologias WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void alternar_situacao_herdado_nao_altera_a_biblioteca() throws Exception {
        long id = idBiblioteca();
        assertThat(status(chamar(patch("/api/tipologias/" + id + "/toggle-status")))).isGreaterThanOrEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT ativo FROM tipologias WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        assertThat(status(mvc.perform(get("/api/tipologias")).andReturn())).isEqualTo(401);
        String restrito = tokenRestrito();
        MockHttpServletRequestBuilder[] rotas = {get("/api/tipologias"), get("/api/tipologias/1"),
                get("/api/tipologias").param("inativos", "true"),
                post("/api/tipologias").contentType(MediaType.APPLICATION_JSON).content("{}"),
                put("/api/tipologias/1").contentType(MediaType.APPLICATION_JSON).content("{}"),
                delete("/api/tipologias/1"), patch("/api/tipologias/1/toggle-status")};
        for (MockHttpServletRequestBuilder req : rotas) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn()))
                    .isEqualTo(403);
        }
    }
}
