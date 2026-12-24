package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Cálculo puro do acompanhamento do limite (FR-003, FR-004, FR-010): BigDecimal, HALF_UP, sem acesso a dados. */
public final class CalculoFaturamento {
    private static final BigDecimal CEM = new BigDecimal("100");
    private static final BigDecimal OITENTA = new BigDecimal("80");
    private static final BigDecimal DOZE = new BigDecimal("12");

    private CalculoFaturamento() {}

    /** Meses do ano de abertura, contando o mês da abertura inteiro até dezembro (de 1 a 12). */
    public static int mesesNoAnoDeAbertura(LocalDate abertura) {
        return 13 - abertura.getMonthValue();
    }

    /** Limite anual vezes meses sobre 12, duas casas HALF_UP. Com 12 meses é o próprio limite anual. */
    public static BigDecimal limiteProporcional(BigDecimal limiteAnual, int meses) {
        return limiteAnual.multiply(BigDecimal.valueOf(meses)).divide(DOZE, 2, RoundingMode.HALF_UP);
    }

    /**
     * O aviso compara os valores exatos (faturamento x 100 contra limite x 80), nunca o percentual arredondado.
     * {@code mesesProporcionais} nulo significa limite anual cheio.
     */
    public static FaturamentoDTO calcular(int ano, BigDecimal faturamento, BigDecimal limiteAnual, Integer limiteHerdadoDe,
            Integer mesesProporcionais, LocalDate vigenciaInicio) {
        BigDecimal fat = faturamento.setScale(2, RoundingMode.HALF_UP);
        BigDecimal anual = limiteAnual.setScale(2, RoundingMode.HALF_UP);
        BigDecimal lim = mesesProporcionais == null ? anual : limiteProporcional(anual, mesesProporcionais);
        BigDecimal percentual = fat.multiply(CEM).divide(lim, 1, RoundingMode.HALF_UP);
        BigDecimal restante = lim.subtract(fat).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal excedente = fat.subtract(lim).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        AvisoLimite aviso = AvisoLimite.NENHUM;
        if (fat.compareTo(lim) >= 0) {
            aviso = AvisoLimite.ULTRAPASSADO;
        } else if (fat.multiply(CEM).compareTo(lim.multiply(OITENTA)) >= 0) {
            aviso = AvisoLimite.ATENCAO;
        }
        return new FaturamentoDTO(ano, fat, lim, anual, mesesProporcionais, percentual, restante, excedente, aviso,
                limiteHerdadoDe, vigenciaInicio);
    }
}
