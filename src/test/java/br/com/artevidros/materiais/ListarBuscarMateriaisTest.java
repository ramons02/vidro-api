package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

/** HU-06 (T005): lista e busca. FR-001, FR-009, CA-1. */
class ListarBuscarMateriaisTest extends MaterialTesteBase {

    private List<String> nomes(MockHttpServletRequestBuilder req) throws Exception {
        MvcResult r = chamar(req);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        List<String> nomes = new ArrayList<>();
        for (JsonNode m : corpo(r).get("dados")) {
            nomes.add(m.get("nome").asString());
        }
        return nomes;
    }

    private void popular() throws Exception {
        cadastrar("Vidro Temperado 8mm", "VIDRO", "M2", "380.00");
        cadastrar("Roldana para box", "FERRAGEM", "UN", "28.00");
        cadastrar("Álcool isopropílico", "ACESSORIO", "KIT", "12.50");
        cadastrar("Perfil U", "PERFIL", "BARRA", "45.00");
        cadastrar("Vidro Antigo", "VIDRO", "M2", "100.00");
        jdbc.update("UPDATE materiais SET ativo = false WHERE nome = 'Vidro Antigo'");
    }

    @Test
    void listaSoAtivosEmOrdemAlfabeticaSemAcento() throws Exception {
        popular();
        assertThat(nomes(get("/api/materiais"))).containsExactly("Álcool isopropílico", "Perfil U", "Roldana para box",
                "Vidro Temperado 8mm");
    }

    @Test
    void incluirInativosMostraTodos() throws Exception {
        popular();
        assertThat(nomes(get("/api/materiais").param("incluirInativos", "true"))).hasSize(5).contains("Vidro Antigo");
    }

    @Test
    void buscaIgnoraAcentoCaixaEEspacos() throws Exception {
        popular();
        assertThat(nomes(get("/api/materiais").param("busca", "alcool"))).containsExactly("Álcool isopropílico");
        assertThat(nomes(get("/api/materiais").param("busca", "  ROLDANA "))).containsExactly("Roldana para box");
        assertThat(nomes(get("/api/materiais").param("busca", "vidro"))).containsExactly("Vidro Temperado 8mm");
        assertThat(nomes(get("/api/materiais").param("busca", "%"))).isEmpty();
    }

    @Test
    void filtraPorCategoria() throws Exception {
        popular();
        assertThat(nomes(get("/api/materiais").param("categoria", "VIDRO"))).containsExactly("Vidro Temperado 8mm");
        assertThat(nomes(get("/api/materiais").param("categoria", "PERFIL"))).containsExactly("Perfil U");
        assertThat(status(chamar(get("/api/materiais").param("categoria", "XYZ")))).isEqualTo(400);
    }

    @Test
    void listaVaziaDevolve200ComMensagem() throws Exception {
        MvcResult r = chamar(get("/api/materiais"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados")).isEmpty();
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Nenhum material encontrado.");
    }

    @Test
    void buscarPorIdTrazPrecoComoTextoOu404() throws Exception {
        long id = cadastrarVidro("Vidro X", "380");
        MvcResult r = chamar(get("/api/materiais/" + id));
        assertThat(status(r)).isEqualTo(200);
        JsonNode m = corpo(r).get("dados");
        assertThat(m.get("preco").isString()).isTrue();
        assertThat(m.get("preco").asString()).isEqualTo("380.00");
        assertThat(m.get("categoria").asString()).isEqualTo("VIDRO");
        assertThat(m.get("unidade").asString()).isEqualTo("M2");
        assertThat(m.get("emUso").asBoolean()).isFalse();
        assertThat(m.get("precoAtualizadoEm").asString()).isNotBlank();
        MvcResult nao = chamar(get("/api/materiais/999999"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Material não encontrado.");
    }
}
