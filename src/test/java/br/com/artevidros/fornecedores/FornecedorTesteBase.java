package br.com.artevidros.fornecedores;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** Base dos testes de fornecedores (HU-21). O banco é limpo pela base de integração. Dados fictícios. */
abstract class FornecedorTesteBase extends AdminIntegracaoBase {

    @BeforeEach
    void limparMateriais() {
        jdbc.update("DELETE FROM materiais");
    }

    protected static String aspas(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    protected static String corpo(String nome, String telefone, String whatsapp, String categorias, String descricao,
            String prazo) {
        return "{\"nome\":" + aspas(nome) + ",\"telefone\":" + aspas(telefone) + ",\"whatsapp\":" + aspas(whatsapp)
                + ",\"categorias\":" + categorias + ",\"descricao\":" + aspas(descricao) + ",\"prazoMedioDias\":" + prazo + "}";
    }

    /** Pedido válido: telefone, uma categoria Vidro e prazo 5. */
    protected static String corpo(String nome) {
        return corpo(nome, "(31) 3333-4444", null, "[\"VIDRO\"]", "Têmpera e lapidação", "5");
    }

    protected MvcResult cadastrarBruto(String corpo) throws Exception {
        return chamarJson(post("/api/fornecedores"), corpo);
    }

    protected long cadastrar(String nome) throws Exception {
        MvcResult r = cadastrarBruto(corpo(nome));
        if (status(r) != 201) {
            throw new IllegalStateException("cadastro falhou: " + status(r));
        }
        return corpo(r).get("dados").get("id").asLong();
    }

    protected JsonNode dados(MvcResult r) throws Exception {
        return corpo(r).get("dados");
    }

    protected String mensagem(MvcResult r) throws Exception {
        return corpo(r).get("mensagem").asString();
    }

    protected long materialVidro(String nome, Long fornecedorId) throws Exception {
        String corpo = "{\"nome\":\"" + nome + "\",\"categoria\":\"VIDRO\",\"unidade\":\"M2\",\"preco\":\"100.00\""
                + ",\"fornecedorId\":" + fornecedorId + "}";
        MvcResult r = chamarJson(post("/api/materiais"), corpo);
        return corpo(r).get("dados").get("id").asLong();
    }
}
