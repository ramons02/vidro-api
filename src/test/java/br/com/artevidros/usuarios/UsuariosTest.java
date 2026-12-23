package br.com.artevidros.usuarios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.auth.IntegracaoBase;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** HU-04: gerenciar usuários. */
@ExtendWith(OutputCaptureExtension.class)
class UsuariosTest extends IntegracaoBase {
    private static final String SENHA = "Senha1234";
    private static final String DONO = "dono@exemplo.com.br";
    private final ObjectMapper json = new ObjectMapper();
    private long donoId;
    private String token;

    @BeforeEach
    void entrarComoDono() throws Exception {
        donoId = criarUsuario(DONO, SENHA);
        token = tokenDe(DONO, SENHA);
    }

    private MvcResult chamar(MockHttpServletRequestBuilder req) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)).andReturn();
    }

    private MvcResult criar(String corpo) throws Exception {
        return chamar(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private String corpoCriar(String nome, String email, String senha) {
        return "{\"nome\":\"" + nome + "\",\"email\":\"" + email + "\",\"senhaProvisoria\":\"" + senha + "\"}";
    }

    private JsonNode corpo(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private long idDe(String email) {
        return jdbc.queryForObject("SELECT id FROM usuarios WHERE email = ?", Long.class, email);
    }

    // FR-001, FR-013, CA-1
    @Test
    void listaComProprioPrimeiroSituacaoEProvisoriaVencidaSemHash() throws Exception {
        criarUsuario("a@exemplo.com.br", SENHA);
        usuarios.criarAdministrador("Aguardando", "b@exemplo.com.br", SENHA);
        usuarios.criarAdministrador("Vencida", "c@exemplo.com.br", SENHA);
        jdbc.update("UPDATE usuarios SET senha_provisoria_expira_em = now() - interval '1 hour' WHERE email = 'c@exemplo.com.br'");
        jdbc.update("UPDATE usuarios SET ativo = false WHERE email = 'a@exemplo.com.br'");
        MvcResult r = chamar(get("/api/usuarios"));
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        JsonNode d = corpo(r).get("dados");
        assertThat(d).hasSize(4);
        assertThat(d.get(0).get("email").asString()).isEqualTo(DONO);
        assertThat(d.get(0).get("voce").asBoolean()).isTrue();
        assertThat(d.get(0).get("situacao").asString()).isEqualTo("ATIVO");
        assertThat(d.get(0).get("perfil").asString()).isEqualTo("ADMIN");
        assertThat(d.get(1).get("situacao").asString()).isEqualTo("DESATIVADO");
        assertThat(d.get(2).get("situacao").asString()).isEqualTo("AGUARDANDO_PRIMEIRO_ACESSO");
        assertThat(d.get(2).get("provisoriaVencida").asBoolean()).isFalse();
        assertThat(d.get(3).get("provisoriaVencida").asBoolean()).isTrue();
        assertThat(d.get(3).get("voce").asBoolean()).isFalse();
        String bruto = r.getResponse().getContentAsString();
        assertThat(bruto).doesNotContain("argon2", "senhaHash", "senha_hash", "tentativas", "bloqueado");
    }

    // FR-002, FR-009, FR-012, CA-2
    @Test
    void criaAdministradorAguardandoPrimeiroAcessoComValidadeDeSeteDiasEIgnoraPerfil() throws Exception {
        MvcResult r = criar("{\"nome\":\"  Dona Dois \",\"email\":\" Dona2@Exemplo.com.br \","
                + "\"senhaProvisoria\":\"Provisoria123\",\"perfil\":\"OUTRO\"}");
        assertThat(r.getResponse().getStatus()).isEqualTo(201);
        JsonNode c = corpo(r);
        assertThat(c.get("mensagem").asString()).isEqualTo("Administrador Dona Dois criado.");
        assertThat(c.get("dados").get("situacao").asString()).isEqualTo("AGUARDANDO_PRIMEIRO_ACESSO");
        assertThat(c.get("dados").get("perfil").asString()).isEqualTo("ADMIN");
        assertThat(r.getResponse().getContentAsString()).doesNotContain("Provisoria123");
        var u = jdbc.queryForMap("SELECT email, senha_hash, senha_provisoria, perfil, ativo,"
                + " EXTRACT(EPOCH FROM (senha_provisoria_expira_em - now()))/86400 AS dias FROM usuarios WHERE email = ?",
                "dona2@exemplo.com.br");
        assertThat((String) u.get("senha_hash")).startsWith("$argon2");
        assertThat(u.get("senha_provisoria")).isEqualTo(true);
        assertThat(u.get("ativo")).isEqualTo(true);
        assertThat(((Number) u.get("dias")).doubleValue()).isBetween(6.99, 7.01);
        // entra com a provisoria e cai na sessao restrita
        assertThat(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dona2@exemplo.com.br\",\"senha\":\"Provisoria123\"}")).andReturn().getResponse()
                .getContentAsString()).contains("\"senhaProvisoria\":true");
    }

    // FR-003, CA-3
    @Test
    void validacoesDaCriacao() throws Exception {
        assertErro(criar(corpoCriar("", "x@exemplo.com.br", "Provisoria1")), 400, "Informe o nome.", "nome");
        assertErro(criar(corpoCriar("a".repeat(121), "x@exemplo.com.br", "Provisoria1")), 400,
                "O nome deve ter no máximo 120 caracteres.", "nome");
        assertErro(criar(corpoCriar("Ana", "abc", "Provisoria1")), 400, "Informe um e-mail válido.", "email");
        assertErro(criar(corpoCriar("Ana", "x@exemplo.com.br", "curta")), 400,
                "A senha provisória deve ter pelo menos 8 caracteres.", "senhaProvisoria");
        assertErro(criar(corpoCriar("Ana", "x@exemplo.com.br", "a1".repeat(65))), 400,
                "A senha provisória deve ter no máximo 128 caracteres.", "senhaProvisoria");
        assertThat(chamar(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("{}")).getResponse()
                .getStatus()).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuarios", Integer.class)).isEqualTo(1);
    }

    private void assertErro(MvcResult r, int status, String mensagem, String campo) throws Exception {
        assertThat(r.getResponse().getStatus()).isEqualTo(status);
        JsonNode c = corpo(r);
        assertThat(c.get("mensagem").asString()).isEqualTo(mensagem);
        assertThat(c.get("erros").get(0).get("campo").asString()).isEqualTo(campo);
    }

    @Test
    void emailDuplicadoComMaiusculasEEspacosRetorna422() throws Exception {
        MvcResult r = criar(corpoCriar("Outro", "  DONO@exemplo.com.br ", "Provisoria1"));
        assertThat(r.getResponse().getStatus()).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Já existe um usuário com esse e-mail.");
    }

    // FR-006, CA-6
    @Test
    void redefinirGeraProvisoriaUmaVezRevogaSessoesEZeraBloqueio() throws Exception {
        long id = criarUsuario("dois@exemplo.com.br", SENHA);
        MvcResult sessao = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dois@exemplo.com.br\",\"senha\":\"" + SENHA + "\"}")).andReturn();
        String renov = sessao.getResponse().getHeader("Set-Cookie");
        renov = renov.substring(renov.indexOf('=') + 1, renov.indexOf(';'));
        jdbc.update("UPDATE usuarios SET tentativas_falhas = 3, bloqueado_ate = now() + interval '10 minutes' WHERE id = ?", id);

        MvcResult r = chamar(post("/api/usuarios/" + id + "/redefinir-senha"));
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        JsonNode c = corpo(r);
        assertThat(c.get("mensagem").asString()).isEqualTo("Nova senha provisória gerada para Usuário Teste.");
        String nova = c.get("dados").get("senhaProvisoria").asString();
        assertThat(nova).hasSize(10);
        var u = jdbc.queryForMap("SELECT senha_hash, senha_provisoria, tentativas_falhas, bloqueado_ate,"
                + " EXTRACT(EPOCH FROM (senha_provisoria_expira_em - now()))/86400 AS dias FROM usuarios WHERE id = ?", id);
        assertThat(encoder.matches(nova, (String) u.get("senha_hash"))).isTrue();
        assertThat(u.get("senha_provisoria")).isEqualTo(true);
        assertThat(u.get("tentativas_falhas")).isEqualTo(0);
        assertThat(u.get("bloqueado_ate")).isNull();
        assertThat(((Number) u.get("dias")).doubleValue()).isBetween(6.99, 7.01);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes WHERE usuario_id = ? AND revogada_em IS NULL",
                Integer.class, id)).isZero();
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", renov))).andReturn()
                .getResponse().getStatus()).isEqualTo(401);
        // a senha so aparece nessa resposta: nenhuma listagem a devolve
        assertThat(chamar(get("/api/usuarios")).getResponse().getContentAsString()).doesNotContain(nova);
        assertThat(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dois@exemplo.com.br\",\"senha\":\"" + nova + "\"}")).andReturn().getResponse()
                .getContentAsString()).contains("\"senhaProvisoria\":true");
    }

    // FR-006, SC-002
    @Test
    void redefinirASiMesmoRetorna422EInexistenteRetorna404() throws Exception {
        MvcResult eu = chamar(post("/api/usuarios/" + donoId + "/redefinir-senha"));
        assertThat(eu.getResponse().getStatus()).isEqualTo(422);
        assertThat(corpo(eu).get("mensagem").asString())
                .isEqualTo("Para trocar a sua própria senha, use Esqueci minha senha no login.");
        MvcResult nao = chamar(post("/api/usuarios/999999/redefinir-senha"));
        assertThat(nao.getResponse().getStatus()).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Usuário não encontrado.");
    }

    // FR-007, CA-7, SC-005
    @Test
    void desativarRecusaLoginRevogaSessoesEDerrubaOTokenAntigoEReativarZeraBloqueio() throws Exception {
        long id = criarUsuario("dois@exemplo.com.br", SENHA);
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dois@exemplo.com.br\",\"senha\":\"" + SENHA + "\"}")).andReturn();
        String renov = login.getResponse().getHeader("Set-Cookie");
        renov = renov.substring(renov.indexOf('=') + 1, renov.indexOf(';'));
        String tokenDois = json.readTree(login.getResponse().getContentAsString()).get("dados").get("tokenAcesso").asString();

        MvcResult r = chamar(post("/api/usuarios/" + id + "/desativar"));
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Usuário desativado.");
        assertThat(corpo(r).get("dados").get("situacao").asString()).isEqualTo("DESATIVADO");
        assertThat(mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + tokenDois)).andReturn()
                .getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", renov))).andReturn()
                .getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dois@exemplo.com.br\",\"senha\":\"" + SENHA + "\"}")).andReturn().getResponse()
                .getStatus()).isEqualTo(403);
        // idempotente
        assertThat(chamar(post("/api/usuarios/" + id + "/desativar")).getResponse().getStatus()).isEqualTo(200);

        jdbc.update("UPDATE usuarios SET tentativas_falhas = 4, bloqueado_ate = now() + interval '5 minutes' WHERE id = ?", id);
        MvcResult re = chamar(post("/api/usuarios/" + id + "/reativar"));
        assertThat(re.getResponse().getStatus()).isEqualTo(200);
        assertThat(corpo(re).get("mensagem").asString()).isEqualTo("Usuário reativado.");
        assertThat(corpo(re).get("dados").get("situacao").asString()).isEqualTo("ATIVO");
        assertThat(jdbc.queryForObject("SELECT tentativas_falhas FROM usuarios WHERE id = ?", Integer.class, id)).isZero();
        assertThat(jdbc.queryForObject("SELECT bloqueado_ate IS NULL FROM usuarios WHERE id = ?", Boolean.class, id)).isTrue();
        assertThat(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"dois@exemplo.com.br\",\"senha\":\"" + SENHA + "\"}")).andReturn().getResponse()
                .getStatus()).isEqualTo(200);
        assertThat(chamar(post("/api/usuarios/999999/desativar")).getResponse().getStatus()).isEqualTo(404);
        assertThat(chamar(post("/api/usuarios/999999/reativar")).getResponse().getStatus()).isEqualTo(404);
    }

    // FR-008, CA-8, SC-002
    @Test
    void naoDesativaASiMesmoInclusivePeloToggleHerdado() throws Exception {
        MvcResult r = chamar(post("/api/usuarios/" + donoId + "/desativar"));
        assertThat(r.getResponse().getStatus()).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Você não pode desativar a si mesmo.");
        MvcResult t = chamar(patch("/api/usuarios/" + donoId + "/toggle-status"));
        assertThat(t.getResponse().getStatus()).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT ativo FROM usuarios WHERE id = ?", Boolean.class, donoId)).isTrue();
        // toggle em outro usuario aplica as mesmas regras do desativar/reativar
        long id = criarUsuario("dois@exemplo.com.br", SENHA);
        assertThat(chamar(patch("/api/usuarios/" + id + "/toggle-status")).getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT ativo FROM usuarios WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(chamar(patch("/api/usuarios/" + id + "/toggle-status")).getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT ativo FROM usuarios WHERE id = ?", Boolean.class, id)).isTrue();
    }

    // FR-010
    @Test
    void exclusaoEEdicaoRespondem405EOUsuarioPermanece() throws Exception {
        long id = criarUsuario("dois@exemplo.com.br", SENHA);
        assertThat(chamar(delete("/api/usuarios/" + id)).getResponse().getStatus()).isEqualTo(405);
        assertThat(chamar(put("/api/usuarios/" + id).contentType(MediaType.APPLICATION_JSON).content("{}")).getResponse()
                .getStatus()).isEqualTo(405);
        assertThat(chamar(patch("/api/usuarios/" + id).contentType(MediaType.APPLICATION_JSON).content("{}")).getResponse()
                .getStatus()).isEqualTo(405);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM usuarios WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void buscarPorIdNaoExpoeHashEInexistenteRetorna404() throws Exception {
        MvcResult r = chamar(get("/api/usuarios/" + donoId));
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("voce").asBoolean()).isTrue();
        assertThat(r.getResponse().getContentAsString()).doesNotContain("argon2");
        assertThat(chamar(get("/api/usuarios/999999")).getResponse().getStatus()).isEqualTo(404);
    }

    // FR-011
    @Test
    void semTokenOu401ESessaoRestritaRecebe403() throws Exception {
        MvcResult sem = mvc.perform(get("/api/usuarios")).andReturn();
        assertThat(sem.getResponse().getStatus()).isEqualTo(401);
        assertThat(sem.getResponse().getHeader("Cache-Control")).contains("no-store");
        usuarios.criarAdministrador("Novo", "novo@exemplo.com.br", SENHA);
        String restrito = tokenDe("novo@exemplo.com.br", SENHA);
        for (MockHttpServletRequestBuilder req : new MockHttpServletRequestBuilder[] {get("/api/usuarios"),
                post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content(corpoCriar("A", "a@b.com", "Provisoria1")),
                post("/api/usuarios/" + donoId + "/desativar"), post("/api/usuarios/" + donoId + "/redefinir-senha")}) {
            assertThat(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn().getResponse().getStatus())
                    .isEqualTo(403);
        }
    }

    // FR-012, SC-004
    @Test
    void nenhumaSenhaOuEmailApareceNosRegistros(CapturedOutput saida) throws Exception {
        criar(corpoCriar("Dona Dois", "dois@exemplo.com.br", "Provisoria123"));
        criar(corpoCriar("Dona Dois", "dois@exemplo.com.br", "Provisoria123"));
        long id = idDe("dois@exemplo.com.br");
        String nova = corpo(chamar(post("/api/usuarios/" + id + "/redefinir-senha"))).get("dados").get("senhaProvisoria").asString();
        chamar(post("/api/usuarios/" + id + "/desativar"));
        assertThat(saida.getAll()).doesNotContain("Provisoria123", nova, "dois@exemplo.com.br", SENHA, token);
    }

    // FR-007 (T012): o filtro consulta a conta a cada requisicao
    @Test
    void contaDesativadaOuComProvisoriaUsandoTokenCompletoRecebe401() throws Exception {
        assertThat(mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + token)).andReturn().getResponse()
                .getStatus()).isEqualTo(200);
        jdbc.update("UPDATE usuarios SET senha_provisoria = true, senha_provisoria_expira_em = now() + interval '1 day'");
        assertThat(mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + token)).andReturn().getResponse()
                .getStatus()).isEqualTo(401);
        jdbc.update("UPDATE usuarios SET senha_provisoria = false, senha_provisoria_expira_em = NULL, ativo = false");
        assertThat(mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + token)).andReturn().getResponse()
                .getStatus()).isEqualTo(401);
    }
}
