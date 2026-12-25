package br.com.artevidros.auth;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.auth.ControleTentativasLogin;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class ControleTentativasLoginTest {
    private final AtomicLong agora = new AtomicLong(1_000_000);
    private final Clock relogio = new Clock() {
        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId z) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(agora.get());
        }
    };
    private final ControleTentativasLogin c = new ControleTentativasLogin(
            new CifradorCampo("chave-de-teste-com-mais-de-trinta-e-dois-caracteres", ""), relogio, 5, 15, 30, 100, 250, 3000);

    @Test
    void atrasoCresceComAsFalhasDaContaEParaNoMaximo() {
        assertThat(c.atrasoMs("a@x.com")).isZero();
        c.registrarFalha("a@x.com", "1.1.1.1");
        assertThat(c.atrasoMs("a@x.com")).isZero();
        c.registrarFalha("a@x.com", "2.2.2.2");
        long dois = c.atrasoMs("a@x.com");
        for (int i = 0; i < 4; i++) {
            c.registrarFalha("a@x.com", "3.3.3." + i);
        }
        long seis = c.atrasoMs("a@x.com");
        assertThat(dois).isEqualTo(250);
        assertThat(seis).isGreaterThan(dois);
        for (int i = 0; i < 40; i++) {
            c.registrarFalha("a@x.com", "4.4.4." + i);
        }
        assertThat(c.atrasoMs("a@x.com")).isEqualTo(3000);
    }

    @Test
    void paresTravamSoOParEContasTemTetoGlobalMaisAlto() {
        for (int i = 0; i < 5; i++) {
            c.registrarFalha("a@x.com", "1.1.1.1");
        }
        assertThat(c.contaBloqueada("a@x.com", "1.1.1.1")).isTrue();
        assertThat(c.contaBloqueada("a@x.com", "9.9.9.9")).isFalse();
        for (int i = 0; i < 100; i++) {
            c.registrarFalha("a@x.com", "7.7." + (i / 200) + "." + i);
        }
        assertThat(c.contaBloqueada("a@x.com", "9.9.9.9")).isTrue();
    }

    @Test
    void contadoresExpiramELimparContaLiberaTodosOsPares() {
        for (int i = 0; i < 5; i++) {
            c.registrarFalha("a@x.com", "1.1.1.1");
        }
        c.limparConta("a@x.com");
        assertThat(c.contaBloqueada("a@x.com", "1.1.1.1")).isFalse();
        for (int i = 0; i < 30; i++) {
            c.registrarFalhaIp("5.5.5.5");
        }
        assertThat(c.segundosBloqueioIp("5.5.5.5")).isPositive();
        agora.addAndGet(15 * 60_000L + 1);
        assertThat(c.segundosBloqueioIp("5.5.5.5")).isZero();
    }
}
