package br.com.artevidros.business.propostas;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/** Validade da proposta: conta a partir do dia do envio no fuso de São Paulo (HU-13, FR-011). */
public final class ValidadeProposta {
    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private ValidadeProposta() {}

    public static LocalDate validoAte(OffsetDateTime envio, int dias) {
        return envio.atZoneSameInstant(FUSO).toLocalDate().plusDays(dias);
    }

    /** O link vale até o fim do último dia: começo do dia seguinte em São Paulo. */
    public static Instant expiraEm(LocalDate validoAte) {
        return validoAte.plusDays(1).atStartOfDay(FUSO).toInstant();
    }
}
