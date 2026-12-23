package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.ValidadeProposta;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;

/** HU-13 (T003): validade contada a partir do envio, no fuso America/Sao_Paulo. FR-011, D8. */
class ValidadeTest {

    @Test
    void envioEm23De12Com15DiasDa07De01() {
        OffsetDateTime envio = OffsetDateTime.parse("2026-12-23T10:15:00-03:00");
        assertThat(ValidadeProposta.validoAte(envio, 15)).isEqualTo(LocalDate.of(2027, 1, 7));
    }

    @Test
    void viradaDeDiaUsaOFusoDeSaoPaulo() {
        // 01h30 UTC de 24/12 ainda é 22h30 de 23/12 em São Paulo
        OffsetDateTime utc = OffsetDateTime.parse("2026-12-24T01:30:00Z");
        assertThat(ValidadeProposta.validoAte(utc, 1)).isEqualTo(LocalDate.of(2026, 12, 24));
        // 03h30 UTC de 24/12 já é 00h30 de 24/12 em São Paulo
        OffsetDateTime depois = OffsetDateTime.parse("2026-12-24T03:30:00Z");
        assertThat(ValidadeProposta.validoAte(depois, 1)).isEqualTo(LocalDate.of(2026, 12, 25));
    }

    @Test
    void expiraNoFimDoDiaDaValidade() {
        LocalDate ate = LocalDate.of(2027, 1, 7);
        Instant expira = ValidadeProposta.expiraEm(ate);
        // 00h00 de 08/01 em São Paulo (UTC-3) é 03h00 UTC
        assertThat(expira).isEqualTo(Instant.parse("2027-01-08T03:00:00Z"));
        assertThat(Instant.parse("2027-01-08T02:59:59Z")).isBefore(expira);
    }

    @Test
    void limitesDeDias() {
        OffsetDateTime envio = OffsetDateTime.parse("2026-12-23T10:00:00-03:00");
        assertThat(ValidadeProposta.validoAte(envio, 1)).isEqualTo(LocalDate.of(2026, 12, 24));
        assertThat(ValidadeProposta.validoAte(envio, 90)).isEqualTo(LocalDate.of(2027, 3, 23));
    }
}
