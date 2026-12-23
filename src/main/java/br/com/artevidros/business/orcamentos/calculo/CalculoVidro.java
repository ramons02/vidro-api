package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;

/** Regra de cálculo do vidro (HU-10), idêntica à do app. Classe pura, só com {@link BigDecimal}. */
public final class CalculoVidro {
    private static final BigDecimal CM2_POR_M2 = new BigDecimal("10000");

    private CalculoVidro() {}

    /** {@code round4(L x A x Q / 10000)}; cada medida é antes arredondada a 1 casa. Escala 4. */
    public static BigDecimal area(BigDecimal larguraCm, BigDecimal alturaCm, int quantidade) {
        BigDecimal cm2 = Arredondamento.meia1(larguraCm).multiply(Arredondamento.meia1(alturaCm))
                .multiply(BigDecimal.valueOf(quantidade));
        return Arredondamento.area4(cm2.divide(CM2_POR_M2));
    }

    /** {@code round2(area x precoM2)}, a partir da área já de 4 casas. Escala 2. */
    public static BigDecimal valor(BigDecimal area, BigDecimal precoM2) {
        return Arredondamento.dinheiro2(area.multiply(precoM2));
    }

    public static ResultadoVidro calcular(BigDecimal larguraCm, BigDecimal alturaCm, int quantidade,
            BigDecimal precoM2) {
        BigDecimal area = area(larguraCm, alturaCm, quantidade);
        return new ResultadoVidro(area, Arredondamento.dinheiro2(area), valor(area, precoM2));
    }
}
