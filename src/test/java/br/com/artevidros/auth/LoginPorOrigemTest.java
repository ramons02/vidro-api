package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

/** Controle de tentativas de login por conta e por origem, com resposta uniforme e sem IP em claro. */
@ExtendWith(OutputCaptureExtension.class)
class LoginPorOrigemTest extends IntegracaoBase {
    private static final String SENHA = "Senha1234";
    private static final String DONO = "dono@exemplo.com.br";
    private static final String ATACANTE = "203.0.113.9";
    private static final String LEGITIMO = "198.51.100.7";

    private MvcResult login(String email, String senha, String ip) throws Exception {
        return mvc.perform(post("/api/auth/login").header("X-Forwarded-For", ip).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}")).andReturn();
    }

    private int status(String email, String senha, String ip) throws Exception {
        return login(email, senha, ip).getResponse().getStatus();
    }

    @Test
    void anonimoDeOutroIpNaoTravaOLoginDoAdministrador() throws Exception {
        criarUsuario(DONO, SENHA);
        for (int i = 0; i < 12; i++) {
            assertThat(status(DONO, "Errada" + i, ATACANTE)).isEqualTo(401);
        }
        assertThat(status(DONO, SENHA, LEGITIMO)).isEqualTo(200);
        // o par do atacante continua travado, mesmo com a senha certa
        assertThat(status(DONO, SENHA, ATACANTE)).isEqualTo(401);
    }

    @Test
    void respostaDeCredencialInvalidaEIgualParaExistenteInexistenteETravada() throws Exception {
        criarUsuario(DONO, SENHA);
        for (int i = 0; i < 5; i++) {
            status(DONO, "Errada" + i, ATACANTE);
            status("fantasma@exemplo.com.br", "Errada" + i, ATACANTE);
        }
        MvcResult travadaExistente = login(DONO, SENHA, ATACANTE);
        MvcResult travadaInexistente = login("fantasma@exemplo.com.br", SENHA, ATACANTE);
        MvcResult livreExistente = login(DONO, "Errada99", LEGITIMO);
        MvcResult livreInexistente = login("outro@exemplo.com.br", "Errada99", LEGITIMO);
        for (MvcResult r : List.of(travadaExistente, travadaInexistente, livreExistente, livreInexistente)) {
            assertThat(r.getResponse().getStatus()).isEqualTo(401);
            assertThat(r.getResponse().getContentAsString()).isEqualTo(livreExistente.getResponse().getContentAsString());
            assertThat(r.getResponse().getHeader("Retry-After")).isNull();
        }
    }

    @Test
    void limitePorIpResponde429IgualParaContaExistenteEInexistente() throws Exception {
        criarUsuario(DONO, SENHA);
        for (int i = 0; i < 30; i++) {
            status("alvo" + i + "@exemplo.com.br", "Errada" + i, ATACANTE);
        }
        MvcResult a = login(DONO, SENHA, ATACANTE);
        MvcResult b = login("fantasma@exemplo.com.br", SENHA, ATACANTE);
        for (MvcResult r : List.of(a, b)) {
            assertThat(r.getResponse().getStatus()).isEqualTo(429);
            assertThat(Long.parseLong(r.getResponse().getHeader("Retry-After"))).isBetween(1L, 900L);
            assertThat(r.getResponse().getContentAsString()).isEqualTo(a.getResponse().getContentAsString());
        }
        assertThat(status(DONO, SENHA, LEGITIMO)).isEqualTo(200);
    }

    @Test
    void loginCertoLimpaOContador() throws Exception {
        criarUsuario(DONO, SENHA);
        for (int i = 0; i < 4; i++) {
            status(DONO, "Errada" + i, LEGITIMO);
        }
        assertThat(status(DONO, SENHA, LEGITIMO)).isEqualTo(200);
        for (int i = 0; i < 4; i++) {
            assertThat(status(DONO, "Errada" + i, LEGITIMO)).isEqualTo(401);
        }
        assertThat(status(DONO, SENHA, LEGITIMO)).isEqualTo(200);
    }

    @Test
    void recuperacaoDeSenhaDestravaOPar() throws Exception {
        long id = criarUsuario(DONO, SENHA);
        for (int i = 0; i < 6; i++) {
            status(DONO, "Errada" + i, ATACANTE);
        }
        assertThat(status(DONO, SENHA, ATACANTE)).isEqualTo(401);
        assertThat(usuarios.redefinirSenha(id, "NovaSenha1234", "NovaSenha1234")).isTrue();
        assertThat(status(DONO, "NovaSenha1234", ATACANTE)).isEqualTo(200);
    }

    @Test
    void nenhumIpFicaEmClaroNoBancoNemNosLogs(CapturedOutput saida) throws Exception {
        criarUsuario(DONO, SENHA);
        for (int i = 0; i < 7; i++) {
            status(DONO, "Errada" + i, ATACANTE);
        }
        status(DONO, SENHA, LEGITIMO);
        List<String> tabelas = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE'",
                String.class);
        for (String t : tabelas) {
            for (String ip : List.of(ATACANTE, LEGITIMO)) {
                Integer n = jdbc.queryForObject("SELECT count(*) FROM \"" + t + "\" x WHERE x::text LIKE ?", Integer.class,
                        "%" + ip + "%");
                assertThat(n).as(t).isZero();
            }
        }
        assertThat(saida.getAll()).doesNotContain(ATACANTE, LEGITIMO);
    }
}
