package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.auth.AuthProperties;
import br.com.artevidros.business.auth.JwtService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private static final String SEGREDO = "segredo-de-teste-com-mais-de-trinta-e-dois-caracteres";

    private JwtService servico(Clock clock) {
        return new JwtService(new AuthProperties(SEGREDO, 15, 12, 30, 5, 15, true), clock);
    }

    @Test
    void emiteEValidaTokenComEscopoDeTrocaDeSenha() {
        JwtService s = servico(Clock.systemUTC());
        var comum = s.validar(s.emitir(7, "ADMIN", false).valor()).orElseThrow();
        assertThat(comum.usuarioId()).isEqualTo(7);
        assertThat(comum.escopo()).isNull();
        var restrito = s.validar(s.emitir(7, "ADMIN", true).valor()).orElseThrow();
        assertThat(restrito.escopo()).isEqualTo("TROCA_SENHA");
    }

    @Test
    void tokenExpiraEmQuinzeMinutos() {
        Instant t0 = Instant.parse("2026-12-23T10:00:00Z");
        String token = servico(Clock.fixed(t0, ZoneOffset.UTC)).emitir(1, "ADMIN", false).valor();
        assertThat(servico(Clock.fixed(t0.plus(Duration.ofMinutes(14)), ZoneOffset.UTC)).validar(token)).isPresent();
        assertThat(servico(Clock.fixed(t0.plus(Duration.ofMinutes(16)), ZoneOffset.UTC)).validar(token)).isEmpty();
    }

    @Test
    void rejeitaTokenAdulteradoOuAssinadoComOutroSegredo() {
        JwtService s = servico(Clock.systemUTC());
        String token = s.emitir(1, "ADMIN", false).valor();
        String[] partes = token.split("\\.");
        assertThat(s.validar(partes[0] + "." + partes[1] + "x." + partes[2])).isEmpty();
        JwtService outro = new JwtService(
                new AuthProperties("outro-segredo-com-mais-de-trinta-e-dois-caracteres!", 15, 12, 30, 5, 15, true),
                Clock.systemUTC());
        assertThat(outro.validar(token)).isEmpty();
        assertThat(s.validar("nao-e-um-token")).isEmpty();
    }
}
