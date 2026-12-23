package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Arredondamento da regra de cálculo: sempre HALF_UP, nunca o bancário. */
public final class Arredondamento {

    private Arredondamento() {}

    /** Uma casa decimal (medidas em cm). */
    public static BigDecimal meia1(BigDecimal v) {
        return v.setScale(1, RoundingMode.HALF_UP);
    }

    /** Quatro casas decimais (área em m²). */
    public static BigDecimal area4(BigDecimal v) {
        return v.setScale(4, RoundingMode.HALF_UP);
    }

    /** Duas casas decimais (valores em R$ e área exibida). */
    public static BigDecimal dinheiro2(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
