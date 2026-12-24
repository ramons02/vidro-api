package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-21 (T007): edição de todos os campos. FR-003, CA-2. */
class FornecedorEdicaoTest extends FornecedorTesteBase {

    @Test
    void editaTodosOsCamposETrocaAsCategorias() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        MvcResult r = chamarJson(put("/api/fornecedores/" + id), corpo("Vidros Exemplo Novo", null, "(31) 98888-7777",
                "[\"FERRAGEM\",\"ACESSORIO\"]", "Outra descrição", "12"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(mensagem(r)).isEqualTo("Fornecedor atualizado.");
        JsonNode f = dados(chamar(get("/api/fornecedores/" + id)));
        assertThat(f.get("nome").asString()).isEqualTo("Vidros Exemplo Novo");
        assertThat(f.get("telefone").isNull()).isTrue();
        assertThat(f.get("whatsapp").asString()).isEqualTo("31988887777");
        assertThat(f.get("descricao").asString()).isEqualTo("Outra descrição");
        assertThat(f.get("prazoMedioDias").asInt()).isEqualTo(12);
        assertThat(f.get("categorias").get(0).asString()).isEqualTo("FERRAGEM");
        assertThat(f.get("categorias")).hasSize(2);
    }

    @Test
    void editarComDadoInvalidoNaoGravaENaoExistenteDa404() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        MvcResult ruim = chamarJson(put("/api/fornecedores/" + id), corpo("Vidros Exemplo", null, null, "[\"VIDRO\"]", null, "5"));
        assertThat(status(ruim)).isEqualTo(400);
        assertThat(ler(jdbc.queryForObject("SELECT telefone_cif FROM fornecedores WHERE id = ?", String.class, id)))
                .isEqualTo("3133334444");
        assertThat(status(chamarJson(put("/api/fornecedores/999999"), corpo("Qualquer")))).isEqualTo(404);
    }

    @Test
    void salvarOMesmoNomeNaEdicaoNaoContaComoRepetido() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        assertThat(status(chamarJson(put("/api/fornecedores/" + id), corpo("  vidros   exemplo ")))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT nome FROM fornecedores WHERE id = ?", String.class, id))
                .isEqualTo("vidros exemplo");
    }
}
