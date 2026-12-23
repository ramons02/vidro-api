package br.com.artevidros.linhasaluminio;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

abstract class LinhaTesteBase extends AdminIntegracaoBase {

    @BeforeEach
    void limparLinhas() {
        jdbc.update("DELETE FROM linhas_aluminio");
    }

    protected static String corpo(String nome, String preco, String trespasse, String desconto) {
        return "{\"nome\":" + aspas(nome) + ",\"precoMetro\":" + aspas(preco) + ",\"trespasseCm\":" + aspas(trespasse)
                + ",\"descontoAlturaCm\":" + aspas(desconto) + "}";
    }

    protected static String aspas(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    protected MvcResult cadastrarBruto(String nome, String preco, String trespasse, String desconto) throws Exception {
        return chamarJson(post("/api/linhas-aluminio"), corpo(nome, preco, trespasse, desconto));
    }

    protected JsonNode cadastrar(String nome, String preco, String trespasse, String desconto) throws Exception {
        return corpo(cadastrarBruto(nome, preco, trespasse, desconto)).get("dados");
    }
}
