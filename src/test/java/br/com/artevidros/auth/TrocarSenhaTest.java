package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** HU-02: troca de senha no primeiro acesso. */
@ExtendWith(OutputCaptureExtension.class)
class TrocarSenhaTest extends IntegracaoBase {
    private static final String PROVISORIA = "Provisoria1";
    private static final String NOVA = "NovaSenha77";
    private static final String EMAIL = "novo@exemplo.com.br";
    private final ObjectMapper json = new ObjectMapper();

    private MvcResult login(String email, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")).andReturn();
    }

    private JsonNode corpo(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private String acesso(MvcResult r) throws Exception {
        return corpo(r).get("dados").get("tokenAcesso").asString();
    }

    private String cookie(MvcResult r) {
        String h = r.getResponse().getHeader("Set-Cookie");
        return h == null ? null : h.substring(h.indexOf('=') + 1, h.indexOf(';'));
    }

    private MvcResult trocar(String token, String nova, String confirmacao) throws Exception {
        var req = post("/api/auth/trocar-senha").contentType(MediaType.APPLICATION_JSON)
                .content("{\"senhaNova\":\"" + nova + "\",\"confirmacao\":\"" + confirmacao + "\"}");
        if (token != null) {
            req.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(req).andReturn();
    }

    private MvcResult entrarProvisoria() throws Exception {
        usuarios.criarAdministrador("Novo", EMAIL, PROVISORIA);
        return login(EMAIL, PROVISORIA);
    }

    // FR-004, CA-4
    @Test
    void trocaComSucessoGravaHashNovoLimpaProvisoriaEDevolveSessaoCompleta() throws Exception {
        String token = acesso(entrarProvisoria());
        MvcResult r = trocar(token, NOVA, NOVA);
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        JsonNode c = corpo(r);
        assertThat(c.get("mensagem").asString()).isEqualTo("Senha alterada com sucesso.");
        assertThat(c.get("dados").get("senhaProvisoria").asBoolean()).isFalse();
        assertThat(r.getResponse().getHeader("Set-Cookie")).contains("av_renovacao=").contains("HttpOnly");
        var linha = jdbc.queryForMap("SELECT senha_hash, senha_provisoria, senha_provisoria_expira_em FROM usuarios");
        assertThat(linha.get("senha_provisoria")).isEqualTo(false);
        assertThat(linha.get("senha_provisoria_expira_em")).isNull();
        assertThat(encoder.matches(NOVA, (String) linha.get("senha_hash"))).isTrue();
        assertThat((String) linha.get("senha_hash")).startsWith("$argon2");
        mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + acesso(r)))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk());
    }

    // FR-002, FR-012, CA-2
    @Test
    void regrasVioladasRetornam400ComErrosPorCampo() throws Exception {
        String token = acesso(entrarProvisoria());
        MvcResult curta = trocar(token, "Ab1", "Ab1");
        assertThat(curta.getResponse().getStatus()).isEqualTo(400);
        JsonNode c = corpo(curta);
        assertThat(c.get("mensagem").asString()).isEqualTo("Corrija os campos indicados.");
        assertThat(c.get("erros").get(0).get("campo").asString()).isEqualTo("senhaNova");
        assertThat(c.get("erros").get(0).get("mensagem").asString()).isEqualTo("A senha deve ter pelo menos 8 caracteres.");
        MvcResult semNumero = trocar(token, "SomenteLetras", "SomenteLetras");
        assertThat(corpo(semNumero).get("erros").get(0).get("mensagem").asString())
                .isEqualTo("A senha deve ter ao menos 1 letra e 1 número.");
        MvcResult igual = trocar(token, PROVISORIA, PROVISORIA);
        assertThat(corpo(igual).get("erros").get(0).get("mensagem").asString())
                .isEqualTo("A nova senha deve ser diferente da senha provisória.");
        MvcResult conf = trocar(token, NOVA, "Diferente1");
        assertThat(corpo(conf).get("erros").get(0).get("campo").asString()).isEqualTo("confirmacao");
        assertThat(jdbc.queryForObject("SELECT senha_provisoria FROM usuarios", Boolean.class)).isTrue();
    }

    @Test
    void corpoSemCamposRetorna400() throws Exception {
        String token = acesso(entrarProvisoria());
        var r = mvc.perform(post("/api/auth/trocar-senha").contentType(MediaType.APPLICATION_JSON).content("{}")
                .header("Authorization", "Bearer " + token)).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
    }

    // FR-005, CA-5, SC-002
    @Test
    void provisoriaERecusadaDepoisDaTrocaEAsSessoesAnterioresSaoRevogadas() throws Exception {
        MvcResult primeiro = entrarProvisoria();
        String renovAntigo = cookie(primeiro);
        MvcResult outra = login(EMAIL, PROVISORIA);
        trocar(acesso(primeiro), NOVA, NOVA);
        assertThat(login(EMAIL, PROVISORIA).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, NOVA).getResponse().getStatus()).isEqualTo(200);
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", renovAntigo)))
                .andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", cookie(outra))))
                .andReturn().getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void sessaoNovaDaTrocaPodeRenovar() throws Exception {
        MvcResult r = trocar(acesso(entrarProvisoria()), NOVA, NOVA);
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", cookie(r))))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    // FR-009, SC-005
    @Test
    void escopoDaTroca() throws Exception {
        String restrito = acesso(entrarProvisoria());
        assertThat(mvc.perform(get("/api/auth/eu").header("Authorization", "Bearer " + restrito)).andReturn()
                .getResponse().getStatus()).isEqualTo(403);
        assertThat(trocar(null, NOVA, NOVA).getResponse().getStatus()).isEqualTo(401);
        criarUsuario("dono@exemplo.com.br", "Senha1234");
        String completo = acesso(login("dono@exemplo.com.br", "Senha1234"));
        MvcResult r = trocar(completo, NOVA, NOVA);
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Acesso negado.");
    }

    // FR-008
    @Test
    void provisoriaVencidaRecusaSoComSenhaCorreta() throws Exception {
        usuarios.criarAdministrador("Novo", EMAIL, PROVISORIA);
        var expira = jdbc.queryForObject("SELECT senha_provisoria_expira_em - now() FROM usuarios", String.class);
        assertThat(expira).isNotNull();
        jdbc.update("UPDATE usuarios SET senha_provisoria_expira_em = now() - interval '1 minute'");
        MvcResult certa = login(EMAIL, PROVISORIA);
        assertThat(certa.getResponse().getStatus()).isEqualTo(403);
        assertThat(corpo(certa).get("mensagem").asString())
                .isEqualTo("Senha provisória vencida. Peça a um administrador para redefinir a senha.");
        MvcResult errada = login(EMAIL, "Errada12345");
        assertThat(errada.getResponse().getStatus()).isEqualTo(401);
        assertThat(corpo(errada).get("mensagem").asString()).isEqualTo("E-mail ou senha inválidos.");
    }

    @Test
    void provisoriaNovaVence7DiasDepoisDaCriacao() {
        usuarios.criarAdministrador("Novo", EMAIL, PROVISORIA);
        Double dias = jdbc.queryForObject(
                "SELECT EXTRACT(EPOCH FROM (senha_provisoria_expira_em - now()))/86400 FROM usuarios", Double.class);
        assertThat(dias).isBetween(6.99, 7.01);
    }

    // FR-006, CA-6
    @Test
    void cancelarESairRevogaSessaoEMantemSenhaEProvisoria() throws Exception {
        MvcResult r = entrarProvisoria();
        String hashAntes = jdbc.queryForObject("SELECT senha_hash FROM usuarios", String.class);
        mvc.perform(post("/api/auth/sair").header("Authorization", "Bearer " + acesso(r))
                .cookie(new Cookie("av_renovacao", cookie(r))));
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", cookie(r)))).andReturn()
                .getResponse().getStatus()).isEqualTo(401);
        assertThat(jdbc.queryForObject("SELECT senha_hash FROM usuarios", String.class)).isEqualTo(hashAntes);
        assertThat(jdbc.queryForObject("SELECT senha_provisoria FROM usuarios", Boolean.class)).isTrue();
        assertThat(login(EMAIL, PROVISORIA).getResponse().getStatus()).isEqualTo(200);
    }

    // FR-010, SC-004
    @Test
    void nenhumaSenhaApareceNosRegistros(CapturedOutput saida) throws Exception {
        String token = acesso(entrarProvisoria());
        trocar(token, "Ab1", "Ab1");
        MvcResult ok = trocar(token, NOVA, NOVA);
        assertThat(saida.getAll()).doesNotContain(PROVISORIA, NOVA, token, acesso(ok), cookie(ok));
    }

    // Corrida: sessao restrita cuja conta ja nao esta mais provisoria perde o escopo (filtro); coberto pelo 401/403.
    @Test
    void contaQueJaTrocouNaoUsaMaisOTokenRestrito() throws Exception {
        String token = acesso(entrarProvisoria());
        trocar(token, NOVA, NOVA);
        MvcResult r = trocar(token, "OutraSenha88", "OutraSenha88");
        assertThat(r.getResponse().getStatus()).isEqualTo(401);
    }
}
