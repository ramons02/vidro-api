package br.com.artevidros.linhasaluminio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

/** HU-07 (T006): listagem. FR-001, CA-1. */
class LinhaAluminioListagemTest extends LinhaTesteBase {

    private List<String> nomes(MockHttpServletRequestBuilder req) throws Exception {
        MvcResult r = chamar(req);
        assertThat(status(r)).isEqualTo(200);
        List<String> nomes = new ArrayList<>();
        for (JsonNode l : corpo(r).get("dados")) {
            nomes.add(l.get("nome").asString());
        }
        return nomes;
    }

    @Test
    void ordemAlfabeticaSemDiferenciarCaixaETodasPorPadrao() throws Exception {
        cadastrar("suprema 25", "1", "1", "1");
        cadastrar("Gold 30", "1", "1", "1");
        cadastrar("Linha 32", "1", "1", "1");
        cadastrar("Antiga", "1", "1", "1");
        jdbc.update("UPDATE linhas_aluminio SET ativo = false WHERE nome = 'Antiga'");
        assertThat(nomes(get("/api/linhas-aluminio"))).containsExactly("Antiga", "Gold 30", "Linha 32", "suprema 25");
        assertThat(nomes(get("/api/linhas-aluminio").param("somenteAtivas", "true")))
                .containsExactly("Gold 30", "Linha 32", "suprema 25");
    }

    @Test
    void listaVaziaEBuscaPorId() throws Exception {
        assertThat(corpo(chamar(get("/api/linhas-aluminio"))).get("dados")).isEmpty();
        long id = cadastrar("Gold 30", "38", "3", "4").get("id").asLong();
        MvcResult r = chamar(get("/api/linhas-aluminio/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("nome").asString()).isEqualTo("Gold 30");
        MvcResult nao = chamar(get("/api/linhas-aluminio/999999"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Linha não encontrada.");
    }
}
