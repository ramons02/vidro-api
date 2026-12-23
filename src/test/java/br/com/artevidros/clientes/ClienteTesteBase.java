package br.com.artevidros.clientes;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import tools.jackson.databind.JsonNode;

abstract class ClienteTesteBase extends AdminIntegracaoBase {

    @BeforeEach
    void limparClientes() {
        jdbc.update("DELETE FROM clientes");
    }

    protected static String corpo(String nome, String telefone, String email, String endereco, String cidade) {
        return "{\"nome\":" + aspas(nome) + ",\"telefone\":" + aspas(telefone) + ",\"email\":" + aspas(email)
                + ",\"endereco\":" + aspas(endereco) + ",\"cidade\":" + aspas(cidade) + "}";
    }

    protected static String aspas(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    /** Cadastra pela API e devolve o cliente criado. */
    protected JsonNode cadastrar(String nome, String telefone, String cidade) throws Exception {
        return corpo(chamarJson(post("/api/clientes"), corpo(nome, telefone, null, null, cidade))).get("dados");
    }
}
