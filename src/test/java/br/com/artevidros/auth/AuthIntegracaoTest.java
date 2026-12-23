package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(OutputCaptureExtension.class)
class AuthIntegracaoTest extends IntegracaoBase {
    private static final String SENHA = "Senha1234";
    private final ObjectMapper json = new ObjectMapper();

    private MvcResult login(String email, String senha, boolean manter) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\",\"manterConectado\":" + manter + "}"))
                .andReturn();
    }

    private String cookie(MvcResult r) {
        String h = r.getResponse().getHeader("Set-Cookie");
        return h == null ? null : h.substring(h.indexOf('=') + 1, h.indexOf(';'));
    }

    private JsonNode corpo(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    // FR-001, CA-1
    @Test
    void loginComSucessoDevolveTokenUsuarioECookieProtegido() throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        MvcResult r = login("  Dono@Exemplo.com.br ", SENHA, false);
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        JsonNode dados = corpo(r).get("dados");
        assertThat(dados.get("tokenAcesso").asString()).isNotBlank();
        assertThat(dados.get("senhaProvisoria").asBoolean()).isFalse();
        assertThat(dados.get("usuario").get("perfil").asString()).isEqualTo("ADMIN");
        assertThat(dados.has("tokenRenovacao")).isFalse();
        String h = r.getResponse().getHeader("Set-Cookie");
        assertThat(h).contains("av_renovacao=").contains("HttpOnly").contains("Secure").contains("SameSite=Strict")
                .contains("Path=/api/auth");
        mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + dados.get("tokenAcesso").asString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.dados.email").value("dono@exemplo.com.br"));
    }

    // FR-002, CA-2, SC-002
    @Test
    void credencialInvalidaTemMesmaRespostaParaEmailInexistenteESenhaErrada() throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        MvcResult errada = login("dono@exemplo.com.br", "SenhaErrada1", false);
        MvcResult inexistente = login("naoexiste@exemplo.com.br", "SenhaErrada1", false);
        assertThat(errada.getResponse().getStatus()).isEqualTo(401);
        assertThat(inexistente.getResponse().getStatus()).isEqualTo(401);
        assertThat(errada.getResponse().getContentAsString()).isEqualTo(inexistente.getResponse().getContentAsString());
        assertThat(corpo(errada).get("mensagem").asString()).isEqualTo("E-mail ou senha inválidos.");
    }

    // FR-003, CA-3
    @Test
    void emailInvalidoRetorna400() throws Exception {
        MvcResult r = login("abc", SENHA, false);
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe um e-mail válido.");
    }

    // FR-004, CA-4
    @Test
    void desativadoComSenhaCorretaRecebe403ESenhaErradaRecebe401Generico() throws Exception {
        long id = criarUsuario("dono@exemplo.com.br", SENHA);
        jdbc.update("UPDATE usuarios SET ativo = false WHERE id = ?", id);
        MvcResult certa = login("dono@exemplo.com.br", SENHA, false);
        assertThat(certa.getResponse().getStatus()).isEqualTo(403);
        assertThat(corpo(certa).get("mensagem").asString()).isEqualTo("Usuário desativado. Fale com um administrador.");
        MvcResult errada = login("dono@exemplo.com.br", "SenhaErrada1", false);
        assertThat(errada.getResponse().getStatus()).isEqualTo(401);
        assertThat(corpo(errada).get("mensagem").asString()).isEqualTo("E-mail ou senha inválidos.");
    }

    // FR-005, CA-5
    @Test
    void senhaProvisoriaGeraSessaoRestritaQueSoPermiteSair() throws Exception {
        usuarios.criarAdministrador("Novo", "novo@exemplo.com.br", SENHA);
        MvcResult r = login("novo@exemplo.com.br", SENHA, false);
        assertThat(corpo(r).get("dados").get("senhaProvisoria").asBoolean()).isTrue();
        String token = corpo(r).get("dados").get("tokenAcesso").asString();
        mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(get("/api/qualquer-rota").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/sair").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    // FR-009
    @Test
    void cincoFalhasBloqueiamPorQuinzeMinutosAteComSenhaCorreta() throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        for (int i = 0; i < 5; i++) {
            assertThat(login("dono@exemplo.com.br", "Errada" + i, false).getResponse().getStatus()).isEqualTo(401);
        }
        MvcResult bloqueada = login("dono@exemplo.com.br", SENHA, false);
        assertThat(bloqueada.getResponse().getStatus()).isEqualTo(429);
        assertThat(corpo(bloqueada).get("mensagem").asString()).startsWith("Muitas tentativas. Tente novamente em");
        OffsetDateTime ate = jdbc.queryForObject("SELECT bloqueado_ate FROM usuarios", OffsetDateTime.class);
        assertThat(Duration.between(OffsetDateTime.now(), ate).toMinutes()).isBetween(13L, 15L);
        jdbc.update("UPDATE usuarios SET bloqueado_ate = now() - interval '1 minute'");
        assertThat(login("dono@exemplo.com.br", SENHA, false).getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT tentativas_falhas FROM usuarios", Integer.class)).isZero();
    }

    // FR-010
    @Test
    void renovacaoValeDozeHorasSemManterETrintaDiasComManter() throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        login("dono@exemplo.com.br", SENHA, false);
        login("dono@exemplo.com.br", SENHA, true);
        var horas = jdbc.queryForList("SELECT EXTRACT(EPOCH FROM (expira_em - now()))/3600 AS h, manter_conectado"
                + " FROM sessoes ORDER BY id");
        assertThat(((Number) horas.get(0).get("h")).doubleValue()).isBetween(11.9, 12.1);
        assertThat(((Number) horas.get(1).get("h")).doubleValue()).isBetween(30 * 24 - 0.1, 30 * 24 + 0.1);
    }

    @Test
    void renovarGiraOTokenEReusoDeTokenRevogadoDerrubaAsSessoes() throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        String antigo = cookie(login("dono@exemplo.com.br", SENHA, false));
        MvcResult nova = mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", antigo)))
                .andExpect(status().isOk()).andReturn();
        String novo = cookie(nova);
        assertThat(novo).isNotEqualTo(antigo);
        mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", antigo))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", novo))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/renovar")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Sessão expirada. Entre novamente."));
    }

    @Test
    void renovarComSessaoExpiradaOuUsuarioDesativadoNega() throws Exception {
        long id = criarUsuario("dono@exemplo.com.br", SENHA);
        String token = cookie(login("dono@exemplo.com.br", SENHA, false));
        jdbc.update("UPDATE sessoes SET expira_em = now() - interval '1 minute'");
        mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", token))).andExpect(status().isUnauthorized());
        String outro = cookie(login("dono@exemplo.com.br", SENHA, false));
        jdbc.update("UPDATE usuarios SET ativo = false WHERE id = ?", id);
        mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", outro))).andExpect(status().isForbidden());
    }

    // FR-007, CA-7, SC-005
    @Test
    void sairRevogaASessaoApagaOCookieENaoPermiteRenovar() throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        MvcResult r = login("dono@exemplo.com.br", SENHA, false);
        String acesso = corpo(r).get("dados").get("tokenAcesso").asString();
        MvcResult sair = mvc.perform(post("/api/auth/sair").header("Authorization", "Bearer " + acesso)
                .cookie(new Cookie("av_renovacao", cookie(r)))).andExpect(status().isOk()).andReturn();
        assertThat(sair.getResponse().getHeader("Set-Cookie")).contains("Max-Age=0");
        mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", cookie(r)))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/sair").header("Authorization", "Bearer " + acesso)).andExpect(status().isOk());
    }

    // FR-014
    @Test
    void rotasProtegidasExigemTokenEUsuarioDesativadoPerdeOAcessoNaHora() throws Exception {
        long id = criarUsuario("dono@exemplo.com.br", SENHA);
        mvc.perform(get("/api/auth/eu")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer lixo")).andExpect(status().isUnauthorized());
        String acesso = corpo(login("dono@exemplo.com.br", SENHA, false)).get("dados").get("tokenAcesso").asString();
        mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + acesso)).andExpect(status().isOk());
        jdbc.update("UPDATE usuarios SET ativo = false WHERE id = ?", id);
        mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + acesso)).andExpect(status().isUnauthorized());
    }

    // FR-011
    @Test
    void naoExisteCadastroAberto() throws Exception {
        mvc.perform(post("/api/usuarios").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/cadastro").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    // FR-012, SC-004
    @Test
    void nenhumSegredoApareceNosRegistros(CapturedOutput saida) throws Exception {
        criarUsuario("dono@exemplo.com.br", SENHA);
        MvcResult ok = login("dono@exemplo.com.br", SENHA, false);
        login("dono@exemplo.com.br", "SenhaErrada99", false);
        login("outro@exemplo.com.br", "SenhaErrada99", false);
        String acesso = corpo(ok).get("dados").get("tokenAcesso").asString();
        assertThat(saida.getAll()).doesNotContain(SENHA, "SenhaErrada99", "dono@exemplo.com.br",
                "outro@exemplo.com.br", acesso, cookie(ok));
    }

    @Test
    void senhaEstaGuardadaComHashArgon2() {
        criarUsuario("dono@exemplo.com.br", SENHA);
        String hash = jdbc.queryForObject("SELECT senha_hash FROM usuarios", String.class);
        assertThat(hash).startsWith("$argon2").doesNotContain(SENHA);
    }
}
