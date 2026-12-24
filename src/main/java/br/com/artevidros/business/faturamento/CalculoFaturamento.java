package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cálculo puro do acompanhamento do limite (FR-003 e FR-004): BigDecimal, HALF_UP, sem acesso a dados. */
public final class CalculoFaturamento {
    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal OITENTA = new BigDecimal("80");

    private CalculoFaturamento() {}

    /** O aviso compara os valores exatos (faturamento x 100 contra limite x 80), nunca o percentual arredondado. */
    public static FaturamentoDTO calcular(int ano, BigDecimal faturamento, BigDecimal limite, Integer limiteHerdadoDe,
            int semDataQuantidade, BigDecimal semDataValor) {
        BigDecimal fat = faturamento.setScale(2, RoundingMode.HALF_UP);
        BigDecimal lim = limite.setScale(2, RoundingMode.HALF_UP);
        BigDecimal percentual = fat.multiply(CEM).divide(lim, 1, RoundingMode.HALF_UP);
        BigDecimal restante = lim.subtract(fat).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal excedente = fat.subtract(lim).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        AvisoLimite aviso = AvisoLimite.NENHUM;
        if (fat.compareTo(lim) >= 0) {
            aviso = AvisoLimite.ULTRAPASSADO;
        } else if (fat.multiply(CEM).compareTo(lim.multiply(OITENTA)) >= 0) {
            aviso = AvisoLimite.ATENCAO;
        }
        return new FaturamentoDTO(ano, fat, lim, percentual, restante, excedente, aviso,
                new FaturamentoDTO.SemDataConclusao(semDataQuantidade, semDataValor.setScale(2, RoundingMode.HALF_UP)),
                limiteHerdadoDe);
    }
}
