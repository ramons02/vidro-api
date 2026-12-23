package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

/** HU-05 (T005): lista e busca. FR-001, FR-002, CA-1, CA-2. */
class ListarBuscarClientesTest extends ClienteTesteBase {

    private List<String> nomes(String url) throws Exception {
        return nomes(get(url));
    }

    private List<String> nomesDaBusca(String busca) throws Exception {
        return nomes(get("/api/clientes").param("busca", busca));
    }

    private List<String> nomes(MockHttpServletRequestBuilder req) throws Exception {
        MvcResult r = chamar(req);
        assertThat(status(r)).isEqualTo(200);
        List<String> nomes = new ArrayList<>();
        for (JsonNode c : corpo(r).get("dados")) {
            nomes.add(c.get("nome").asString());
        }
        return nomes;
    }

    private void popular() throws Exception {
        cadastrar("Zélia Exemplo", "31988221010", "Betim");
        cadastrar("João Batista", "3133221010", "Belo Horizonte");
        cadastrar("Ana Exemplo", null, null);
        cadastrar("Álvaro Teste", "11977776666", "São Paulo");
        cadastrar("Inativo Exemplo", null, null);
        jdbc.update("UPDATE clientes SET ativo = false WHERE nome = 'Inativo Exemplo'");
    }

    @Test
    void listaSoAtivosEmOrdemAlfabeticaSemConsiderarAcento() throws Exception {
        popular();
        MvcResult r = chamar(get("/api/clientes"));
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        assertThat(nomes("/api/clientes")).containsExactly("Álvaro Teste", "Ana Exemplo", "João Batista", "Zélia Exemplo");
    }

    @Test
    void incluirDesativadosMostraTodos() throws Exception {
        popular();
        assertThat(nomes("/api/clientes?incluirDesativados=true")).hasSize(5).contains("Inativo Exemplo");
    }

    @Test
    void buscaPorNomeComESemAcentoECaixaEEspacosNasPontas() throws Exception {
        popular();
        assertThat(nomesDaBusca("joao")).containsExactly("João Batista");
        assertThat(nomesDaBusca("JOÃO")).containsExactly("João Batista");
        assertThat(nomesDaBusca("  bati ")).containsExactly("João Batista");
        assertThat(nomesDaBusca("alvaro")).containsExactly("Álvaro Teste");
        assertThat(nomesDaBusca("exemplo")).containsExactly("Ana Exemplo", "Zélia Exemplo");
    }

    @Test
    void buscaPorParteDoTelefoneIgnoraAMascara() throws Exception {
        popular();
        assertThat(nomesDaBusca("98822")).containsExactly("Zélia Exemplo");
        assertThat(nomesDaBusca("(31) 98822-10"))
                .containsExactly("Zélia Exemplo");
        assertThat(nomesDaBusca("1010")).containsExactly("João Batista", "Zélia Exemplo");
    }

    @Test
    void coringasDoLikeNaoCasamTudo() throws Exception {
        popular();
        assertThat(nomesDaBusca("%")).isEmpty();
        assertThat(nomesDaBusca("_")).isEmpty();
    }

    @Test
    void semResultadoDevolveListaVaziaEMensagem() throws Exception {
        popular();
        MvcResult r = chamar(get("/api/clientes?busca=inexistente"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados")).isEmpty();
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Nenhum cliente encontrado.");
    }

    @Test
    void buscarPorIdDevolveOClienteOu404() throws Exception {
        long id = cadastrar("Maria Exemplo", "31988221010", "Betim").get("id").asLong();
        MvcResult r = chamar(get("/api/clientes/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("nome").asString()).isEqualTo("Maria Exemplo");
        MvcResult nao = chamar(get("/api/clientes/999999"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Cliente não encontrado.");
    }
}
