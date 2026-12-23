package br.com.artevidros.auth;

import br.com.artevidros.business.usuarios.IUsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Sobe um PostgreSQL real em contêiner, uma única vez para todas as classes de teste. */
@SpringBootTest(properties = {
        "app.jwt.secret=segredo-de-teste-com-mais-de-trinta-e-dois-caracteres",
        "app.auth.cookie-seguro=true"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
abstract class IntegracaoBase {
    private static final PostgreSQLContainer BANCO = new PostgreSQLContainer("postgres:17-alpine");

    static {
        BANCO.start();
    }

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", BANCO::getJdbcUrl);
        registro.add("spring.datasource.username", BANCO::getUsername);
        registro.add("spring.datasource.password", BANCO::getPassword);
    }

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected PasswordEncoder encoder;
    @Autowired
    protected IUsuarioService usuarios;

    @Autowired
    protected EnviadorEmailFake emails;

    @BeforeEach
    void limparBanco() {
        emails.limpar();
        jdbc.update("DELETE FROM recuperacoes_senha");
        jdbc.update("DELETE FROM sessoes");
        jdbc.update("DELETE FROM usuarios");
    }

    /** Cria um usuário ativo com senha definitiva. */
    protected long criarUsuario(String email, String senha) {
        usuarios.criarAdministrador("Usuário Teste", email, senha);
        jdbc.update("UPDATE usuarios SET senha_provisoria = false, senha_provisoria_expira_em = NULL WHERE email = ?", email);
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, email);
    }
}
