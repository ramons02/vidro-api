package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.business.auth.MensagemEmail;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** HU-03: recuperar a senha por e-mail. */
@ExtendWith(OutputCaptureExtension.class)
class RecuperacaoSenhaTest extends IntegracaoBase {
    private static final String SENHA = "Senha1234";
    private static final String NOVA = "NovaSenha77";
    private static final String EMAIL = "dono@exemplo.com.br";
    private static final String MSG_PEDIDO = "Se o e-mail estiver cadastrado, você receberá o link em instantes.";
    private static final String MSG_LINK = "Este link não é mais válido. Peça um novo link.";
    private final ObjectMapper json = new ObjectMapper();

    private MvcResult pedir(String email) throws Exception {
        return mvc.perform(post("/api/auth/recuperar-senha").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\"}")).andReturn();
    }

    private MvcResult validar(String token) throws Exception {
        return mvc.perform(post("/api/auth/redefinir-senha/validar").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\"}")).andReturn();
    }

    private MvcResult redefinir(String token, String nova, String conf) throws Exception {
        return mvc.perform(post("/api/auth/redefinir-senha").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + token + "\",\"senhaNova\":\"" + nova + "\",\"confirmacao\":\"" + conf + "\"}"))
                .andReturn();
    }

    private MvcResult login(String email, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")).andReturn();
    }

    private JsonNode corpo(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private void esperarEmails(int total) {
        await().atMost(Duration.ofSeconds(10)).until(() -> emails.enviadas.size() >= total);
    }

    /** Espera o processamento assíncrono dos pedidos terminar (nenhuma thread de pedido pendente). */
    private void esperarPedidos(int total) {
        await().atMost(Duration.ofSeconds(10)).until(
                () -> jdbc.queryForObject("SELECT count(*) FROM recuperacoes_senha", Integer.class) >= total);
    }

    private String tokenDoEmail(MensagemEmail m) {
        Matcher mt = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(m.texto());
        assertThat(mt.find()).isTrue();
        return mt.group(1);
    }

    private String pedirETokenDeUsuarioAtivo() throws Exception {
        criarUsuario(EMAIL, SENHA);
        pedir(EMAIL);
        esperarEmails(1);
        return tokenDoEmail(emails.enviadas.get(emails.enviadas.size() - 1));
    }

    // FR-004, FR-013, CA-4
    @Test
    void pedidoDeUsuarioAtivoCriaRegistroEEnviaEmailComLinkEPrazo() throws Exception {
        criarUsuario(EMAIL, SENHA);
        MvcResult r = pedir("  Dono@Exemplo.com.br ");
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_PEDIDO);
        esperarEmails(1);
        MensagemEmail m = emails.enviadas.get(0);
        assertThat(m.para()).isEqualTo(EMAIL);
        assertThat(m.assunto()).isEqualTo("Recuperação de senha - Arte Vidros");
        assertThat(m.texto()).contains("http://localhost:3000/sistema/redefinir-senha?token=")
                .contains("O link vale por 30 minutos e só pode ser usado uma vez.")
                .contains("Se você não pediu a recuperação, ignore esta mensagem; sua senha não muda.")
                .contains("Arte Vidros").doesNotContain(SENHA);
        assertThat(m.html()).contains("redefinir-senha?token=");
        assertThat(m.texto() + m.assunto() + m.html()).doesNotMatch("(?s).*[\\x{1F000}-\\x{1FFFF}\\x{2600}-\\x{27BF}].*");
        String token = tokenDoEmail(m);
        assertThat(token).hasSizeGreaterThanOrEqualTo(43);
        String hash = jdbc.queryForObject("SELECT token_hash FROM recuperacoes_senha", String.class);
        assertThat(hash).hasSize(64).isNotEqualTo(token);
        Double min = jdbc.queryForObject(
                "SELECT EXTRACT(EPOCH FROM (expira_em - data_hora_criacao))/60 FROM recuperacoes_senha", Double.class);
        assertThat(min).isBetween(29.9, 30.1);
    }

    // FR-003, SC-002
    @Test
    void respostaIgualParaInexistenteDesativadoAtivoEExcedenteSemEmailParaOsNaoAtivos() throws Exception {
        criarUsuario(EMAIL, SENHA);
        long inativo = criarUsuario("inativo@exemplo.com.br", SENHA);
        jdbc.update("UPDATE usuarios SET ativo = false WHERE id = ?", inativo);
        String esperado = null;
        for (String e : new String[] {"naoexiste@exemplo.com.br", "inativo@exemplo.com.br", EMAIL, EMAIL, EMAIL, EMAIL}) {
            MvcResult r = pedir(e);
            assertThat(r.getResponse().getStatus()).isEqualTo(200);
            String c = r.getResponse().getContentAsString();
            esperado = esperado == null ? c : esperado;
            assertThat(c).isEqualTo(esperado);
            assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        }
        esperarEmails(3);
        Thread.sleep(500);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM recuperacoes_senha", Integer.class)).isEqualTo(3);
        assertThat(emails.enviadas).allMatch(m -> m.para().equals(EMAIL));
    }

    // FR-002, CA-2
    @Test
    void emailInvalidoRetorna400ComCampoEmail() throws Exception {
        MvcResult r = pedir("abc");
        assertThat(r.getResponse().getStatus()).isEqualTo(400);
        JsonNode c = corpo(r);
        assertThat(c.get("mensagem").asString()).isEqualTo("Informe um e-mail válido.");
        assertThat(c.get("erros").get(0).get("campo").asString()).isEqualTo("email");
        MvcResult vazio = mvc.perform(post("/api/auth/recuperar-senha").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andReturn();
        assertThat(vazio.getResponse().getStatus()).isEqualTo(400);
        assertThat(emails.enviadas).isEmpty();
    }

    // FR-009 e FR-005: limite e substituicao
    @Test
    void pedidoNovoInvalidaOsAnterioresEOLimiteEDeTresPorHora() throws Exception {
        criarUsuario(EMAIL, SENHA);
        pedir(EMAIL);
        esperarEmails(1);
        String primeiro = tokenDoEmail(emails.enviadas.get(0));
        pedir(EMAIL);
        esperarEmails(2);
        String segundo = tokenDoEmail(emails.enviadas.get(1));
        assertThat(validar(primeiro).getResponse().getStatus()).isEqualTo(410);
        assertThat(validar(segundo).getResponse().getStatus()).isEqualTo(200);
        pedir(EMAIL);
        esperarEmails(3);
        pedir(EMAIL);
        Thread.sleep(500);
        assertThat(emails.enviadas).hasSize(3);
        // passada uma hora, volta a aceitar
        jdbc.update("UPDATE recuperacoes_senha SET data_hora_criacao = now() - interval '2 hours'");
        pedir(EMAIL);
        esperarEmails(4);
    }

    // FR-005, CA-5, SC-005
    @Test
    void linkValidoUsadoVencidoEInexistente() throws Exception {
        String token = pedirETokenDeUsuarioAtivo();
        MvcResult ok = validar(token);
        assertThat(ok.getResponse().getStatus()).isEqualTo(200);
        assertThat(corpo(ok).get("dados").get("valido").asBoolean()).isTrue();
        assertThat(ok.getResponse().getContentAsString()).doesNotContain(EMAIL);
        assertThat(ok.getResponse().getHeader("Cache-Control")).contains("no-store");
        MvcResult inexistente = validar("tokeninexistente");
        assertThat(inexistente.getResponse().getStatus()).isEqualTo(410);
        assertThat(corpo(inexistente).get("mensagem").asString()).isEqualTo(MSG_LINK);
        jdbc.update("UPDATE recuperacoes_senha SET expira_em = now() - interval '1 minute'");
        assertThat(validar(token).getResponse().getStatus()).isEqualTo(410);
        assertThat(redefinir(token, NOVA, NOVA).getResponse().getStatus()).isEqualTo(410);
        assertThat(login(EMAIL, NOVA).getResponse().getStatus()).isEqualTo(401);
    }

    // FR-007, CA-4, SC-005
    @Test
    void redefinirGravaHashZeraBloqueioEProvisoriaMarcaUsoERevogaSessoes() throws Exception {
        long id = criarUsuario(EMAIL, SENHA);
        String renov = login(EMAIL, SENHA).getResponse().getHeader("Set-Cookie");
        renov = renov.substring(renov.indexOf('=') + 1, renov.indexOf(';'));
        jdbc.update("UPDATE usuarios SET senha_provisoria = true, senha_provisoria_expira_em = now() + interval '1 day',"
                + " tentativas_falhas = 3, bloqueado_ate = now() + interval '10 minutes' WHERE id = ?", id);
        pedir(EMAIL);
        esperarEmails(1);
        String token = tokenDoEmail(emails.enviadas.get(0));
        MvcResult r = redefinir(token, NOVA, NOVA);
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Senha alterada com sucesso. Entre com a nova senha.");
        assertThat(r.getResponse().getHeader("Set-Cookie")).isNull();
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        var u = jdbc.queryForMap("SELECT senha_hash, senha_provisoria, senha_provisoria_expira_em, tentativas_falhas,"
                + " bloqueado_ate FROM usuarios WHERE id = ?", id);
        assertThat(encoder.matches(NOVA, (String) u.get("senha_hash"))).isTrue();
        assertThat(u.get("senha_provisoria")).isEqualTo(false);
        assertThat(u.get("senha_provisoria_expira_em")).isNull();
        assertThat(u.get("tentativas_falhas")).isEqualTo(0);
        assertThat(u.get("bloqueado_ate")).isNull();
        assertThat(jdbc.queryForObject("SELECT usado_em IS NOT NULL FROM recuperacoes_senha", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM sessoes WHERE revogada_em IS NULL", Integer.class)).isZero();
        assertThat(mvc.perform(post("/api/auth/renovar").cookie(new Cookie("av_renovacao", renov))).andReturn()
                .getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, SENHA).getResponse().getStatus()).isEqualTo(401);
        assertThat(login(EMAIL, NOVA).getResponse().getStatus()).isEqualTo(200);
        // link de uso unico
        assertThat(redefinir(token, "OutraSenha88", "OutraSenha88").getResponse().getStatus()).isEqualTo(410);
    }

    // FR-004, CA-4
    @Test
    void redefinirComRegrasVioladasRetorna400EMantemOLinkValido() throws Exception {
        String token = pedirETokenDeUsuarioAtivo();
        MvcResult curta = redefinir(token, "Ab1", "Ab1");
        assertThat(curta.getResponse().getStatus()).isEqualTo(400);
        assertThat(corpo(curta).get("erros").get(0).get("campo").asString()).isEqualTo("senhaNova");
        MvcResult conf = redefinir(token, NOVA, "Diferente1");
        assertThat(corpo(conf).get("erros").get(0).get("campo").asString()).isEqualTo("confirmacao");
        assertThat(validar(token).getResponse().getStatus()).isEqualTo(200);
        // a mesma senha atual e aceita (D7)
        assertThat(redefinir(token, SENHA, SENHA).getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void contaDesativadaDepoisDoPedidoRecusaOLink() throws Exception {
        String token = pedirETokenDeUsuarioAtivo();
        jdbc.update("UPDATE usuarios SET ativo = false");
        assertThat(redefinir(token, NOVA, NOVA).getResponse().getStatus()).isEqualTo(410);
    }

    // FR-010: o envio e assincrono e a resposta nao espera por ele
    @Test
    void respostaNaoEsperaOEnvioDoEmail() throws Exception {
        criarUsuario(EMAIL, SENHA);
        emails.atrasoMs = 1500;
        long t0 = System.nanoTime();
        MvcResult r = pedir(EMAIL);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        assertThat(r.getResponse().getStatus()).isEqualTo(200);
        assertThat(ms).isLessThan(1000);
        esperarEmails(1);
    }

    // FR-008, SC-004
    @Test
    void nenhumSegredoApareceNosRegistrosNemComFalhaDeEnvio(CapturedOutput saida) throws Exception {
        criarUsuario(EMAIL, SENHA);
        emails.falhar = true;
        pedir(EMAIL);
        esperarPedidos(1);
        Thread.sleep(500);
        emails.falhar = false;
        pedir(EMAIL);
        esperarEmails(1);
        String token = tokenDoEmail(emails.enviadas.get(0));
        redefinir(token, NOVA, NOVA);
        assertThat(saida.getAll()).doesNotContain(EMAIL, token, NOVA, SENHA, "redefinir-senha?token");
    }

    @Test
    void falhaDeEnvioNaoQuebraAResposta() throws Exception {
        criarUsuario(EMAIL, SENHA);
        emails.falhar = true;
        assertThat(pedir(EMAIL).getResponse().getStatus()).isEqualTo(200);
        esperarPedidos(1);
        Thread.sleep(300);
    }
}
