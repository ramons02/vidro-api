package br.com.artevidros.orcamentos;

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

/** HU-11 (T019): acesso só do Administrador, sem dado pessoal ou valor em log, sem rotas de exclusão. FR-014. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaOrcamentoTest extends OrcamentoTesteBase {

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        var sem = mvc.perform(get("/api/orcamentos/1")).andReturn();
        assertThat(status(sem)).isEqualTo(401);
        assertThat(sem.getResponse().getHeader("Cache-Control")).contains("no-store");
        assertThat(status(mvc.perform(post("/api/orcamentos").contentType(MediaType.APPLICATION_JSON).content(corpoPadrao()))
                .andReturn())).isEqualTo(401);
        String restrito = tokenRestrito();
        MockHttpServletRequestBuilder[] rotas = {get("/api/orcamentos/1"),
                post("/api/orcamentos").contentType(MediaType.APPLICATION_JSON).content(corpoPadrao()),
                put("/api/orcamentos/1").contentType(MediaType.APPLICATION_JSON).content(comVersao(corpoPadrao(), 1))};
        for (MockHttpServletRequestBuilder req : rotas) {
            var r = mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(status(r)).isEqualTo(403);
            assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        }
    }

    @Test
    void naoExistemRotasQueInativemOuExcluamOrcamento() throws Exception {
        long id = criarPadrao().get("id").asLong();
        for (MockHttpServletRequestBuilder req : new MockHttpServletRequestBuilder[] {
                patch("/api/orcamentos/" + id + "/toggle-status"), delete("/api/orcamentos/" + id),
                post("/api/orcamentos/" + id + "/desativar")}) {
            assertThat(status(chamar(req))).isBetween(400, 405);
        }
        assertThat(jdbc.queryForObject("SELECT ativo FROM orcamentos WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void nenhumDadoPessoalNemValorApareceNosRegistros(CapturedOutput saida) throws Exception {
        long cliente = cadastrarCliente("Fulano Sigiloso");
        String corpo = corpoOrcamento(cliente, "Obra Secretissima da Rua Oculta", null, umItem());
        long id = criar(corpo).get("id").asLong();
        criarBruto(corpoOrcamento(cliente, "", null, umItem()));
        chamarJson(put("/api/orcamentos/" + id), comVersao(corpo, 1));
        chamarJson(put("/api/orcamentos/" + id), comVersao(corpo, 1));
        chamar(get("/api/orcamentos/" + id));
        assertThat(saida.getAll()).doesNotContain("Sigiloso", "Secretissima", "Rua Oculta", "996.36", "866.40", "129.96");
    }
}
