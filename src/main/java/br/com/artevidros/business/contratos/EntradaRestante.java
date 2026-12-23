package br.com.artevidros.business.contratos;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Entrada e restante do contrato (FR-014): entrada arredondada meio para cima, restante por subtração. */
public final class EntradaRestante {
    public record Resultado(BigDecimal entrada, BigDecimal restante) {}

    private static final BigDecimal CEM = new BigDecimal("100");

    private EntradaRestante() {}

    public static Resultado calcular(BigDecimal total, BigDecimal percentual) {
        BigDecimal t = total.setScale(2, RoundingMode.HALF_UP);
        BigDecimal entrada = t.multiply(percentual).divide(CEM, 2, RoundingMode.HALF_UP);
        return new Resultado(entrada, t.subtract(entrada));
    }
}
