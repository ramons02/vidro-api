package br.com.artevidros.auth;

import br.com.artevidros.business.usuarios.IUsuarioService;
import br.com.artevidros.core.seguranca.CifradorCampo;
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
        "app.auth.cookie-seguro=true",
        "app.auth.atraso-passo-ms=2",
        "app.auth.atraso-max-ms=20",
        "arte-vidros.chave-dados=chave-de-teste-com-mais-de-trinta-e-dois-caracteres"
})
@AutoConfigureMockMvc(print = MockMvcPrint.NONE)
public abstract class IntegracaoBase {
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
    @Autowired
    protected br.com.artevidros.business.auth.ControleTentativasLogin controleLogin;
    @Autowired
    protected CifradorCampo cifradorDeTeste;

    /** Valor cifrado como a aplicação grava (os dados pessoais nunca ficam em claro no banco). */
    protected String cif(String valor) {
        return cifradorDeTeste.cifrar(valor);
    }

    /** Valor decifrado de uma coluna cifrada lida direto do banco. */
    protected String ler(String cifrado) {
        return cifradorDeTeste.decifrar(cifrado);
    }

    /** Id do usuário pelo e-mail, via índice cego (a coluna em claro não existe). */
    protected long idDoUsuario(String email) {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE email_idx = ?", Long.class,
                cifradorDeTeste.indice("usuario.email", email));
    }

    @BeforeEach
    void limparBanco() {
        emails.limpar();
        controleLogin.limparTudo();
        jdbc.update("DELETE FROM dados_vidracaria");
        jdbc.update("DELETE FROM recibos");
        jdbc.update("DELETE FROM contratos");
        jdbc.update("DELETE FROM modelos_contrato WHERE versao > 1");
        jdbc.update("UPDATE modelos_contrato SET ativo = true, exemplo = true, usuario_id = NULL");
        jdbc.update("DELETE FROM estoque_movimentos");
        jdbc.update("DELETE FROM estoque_itens");
        jdbc.update("DELETE FROM agendamentos");
        jdbc.update("DELETE FROM sincronizacao_operacoes");
        jdbc.update("DELETE FROM sincronizacao_removidos");
        jdbc.update("DELETE FROM lancamentos_financeiros");
        jdbc.update("DELETE FROM guia_etapas");
        jdbc.update("DELETE FROM entregas_obra");
        jdbc.update("DELETE FROM envios_plano_corte");
        jdbc.update("DELETE FROM envios_tempera");
        jdbc.update("UPDATE materiais SET fornecedor_id = NULL WHERE fornecedor_id IS NOT NULL");
        jdbc.update("DELETE FROM fornecedor_categorias");
        jdbc.update("DELETE FROM fornecedores");
        jdbc.update("DELETE FROM projeto_tempera_itens");
        jdbc.update("DELETE FROM orcamento_item_cortes");
        jdbc.execute("TRUNCATE assinaturas_proposta");
        jdbc.update("DELETE FROM propostas_pdf");
        jdbc.update("DELETE FROM projeto_3d_ambientes");
        jdbc.update("DELETE FROM projeto_3d_links");
        jdbc.update("DELETE FROM proposta_links");
        jdbc.update("DELETE FROM orcamento_itens_esquadria");
        jdbc.update("DELETE FROM orcamento_itens");
        jdbc.update("DELETE FROM orcamentos");
        jdbc.update("DELETE FROM vendas_externas");
        jdbc.update("DELETE FROM solicitacoes_titular");
        jdbc.update("DELETE FROM recuperacoes_senha");
        jdbc.update("DELETE FROM sessoes");
        jdbc.update("DELETE FROM usuarios");
    }

    /** Cria um usuário ativo com senha definitiva. */
    protected long criarUsuario(String email, String senha) {
        usuarios.criarAdministrador("Usuário Teste", email, senha);
        long id = idDoUsuario(email);
        jdbc.update("UPDATE usuarios SET senha_provisoria = false, senha_provisoria_expira_em = NULL WHERE id = ?", id);
        return id;
    }

    /** Faz login e devolve o token de acesso (a conta deve existir e a senha estar correta). */
    protected String tokenDe(String email, String senha) throws Exception {
        String corpo = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")).andReturn().getResponse()
                .getContentAsString();
        return new tools.jackson.databind.ObjectMapper().readTree(corpo).get("dados").get("tokenAcesso").asString();
    }
}
