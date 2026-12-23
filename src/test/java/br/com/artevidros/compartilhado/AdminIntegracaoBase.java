package br.com.artevidros.compartilhado;

import br.com.artevidros.auth.IntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Base dos testes de módulos de cadastro: já entra como Administrador e oferece chamadas com o token. */
public abstract class AdminIntegracaoBase extends IntegracaoBase {
    protected static final String SENHA = "Senha1234";
    protected static final String DONO = "dono@exemplo.com.br";
    protected final ObjectMapper json = new ObjectMapper();
    protected String token;

    @BeforeEach
    void entrarComoAdministrador() throws Exception {
        criarUsuario(DONO, SENHA);
        token = tokenDe(DONO, SENHA);
    }

    protected MvcResult chamar(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)).andReturn();
    }

    protected MvcResult chamarJson(MockHttpServletRequestBuilder req, String corpo) throws Exception {
        return chamar(req.contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    protected JsonNode corpo(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    protected int status(MvcResult r) {
        return r.getResponse().getStatus();
    }

    /** Token de uma sessão restrita à troca de senha (conta com senha provisória). */
    protected String tokenRestrito() throws Exception {
        usuarios.criarAdministrador("Novo", "novo@exemplo.com.br", SENHA);
        return tokenDe("novo@exemplo.com.br", SENHA);
    }
}
