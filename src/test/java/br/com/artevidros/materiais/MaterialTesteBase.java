package br.com.artevidros.materiais;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

abstract class MaterialTesteBase extends AdminIntegracaoBase {

    @BeforeEach
    void limparMateriais() {
        jdbc.update("DELETE FROM materiais");
    }

    protected static String corpo(String nome, String categoria, String unidade, String preco) {
        return "{\"nome\":" + aspas(nome) + ",\"categoria\":" + aspas(categoria) + ",\"unidade\":" + aspas(unidade)
                + ",\"preco\":" + aspas(preco) + "}";
    }

    protected static String aspas(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    protected MvcResult cadastrarBruto(String nome, String categoria, String unidade, String preco) throws Exception {
        return chamarJson(post("/api/materiais"), corpo(nome, categoria, unidade, preco));
    }

    protected JsonNode cadastrar(String nome, String categoria, String unidade, String preco) throws Exception {
        return corpo(cadastrarBruto(nome, categoria, unidade, preco)).get("dados");
    }

    protected long cadastrarVidro(String nome, String preco) throws Exception {
        return cadastrar(nome, "VIDRO", "M2", preco).get("id").asLong();
    }
}
