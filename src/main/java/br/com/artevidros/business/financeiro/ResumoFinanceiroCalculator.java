package br.com.artevidros.business.financeiro;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cálculo puro do financeiro (HU-19), sem banco. Todo valor monetário é {@link BigDecimal} com 2 casas e
 * {@code HALF_UP}; a margem tem 1 casa. As somas chegam prontas das consultas do repositório.
 */
public final class ResumoFinanceiroCalculator {
    public static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);
    private static final BigDecimal CEM = BigDecimal.valueOf(100);
    private static final int MESES_DO_GRAFICO = 6;

    private ResumoFinanceiroCalculator() {}

    /** Duas parcelas previstas: entrada e restante. */
    public record Parcelas(BigDecimal entrada, BigDecimal restante) {}

    /** Receita realizada de um mês do gráfico. */
    public record ReceitaMes(YearMonth mes, BigDecimal receita) {}

    public static BigDecimal escala2(BigDecimal valor) {
        return (valor == null ? BigDecimal.ZERO : valor).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal lucro(BigDecimal receitas, BigDecimal despesas) {
        return escala2(receitas).subtract(escala2(despesas));
    }

    /** Lucro dividido pelas receitas vezes 100, com 1 casa; nula quando as receitas são zero. */
    public static BigDecimal margemPercentual(BigDecimal lucro, BigDecimal receitas) {
        BigDecimal base = escala2(receitas);
        if (base.signum() == 0) {
            return null;
        }
        return escala2(lucro).divide(base, 6, RoundingMode.HALF_UP).multiply(CEM).setScale(1, RoundingMode.HALF_UP);
    }

    /** Valor da obra menos o recebido, no mínimo zero. */
    public static BigDecimal saldoPendente(BigDecimal valorObra, BigDecimal recebido) {
        BigDecimal saldo = escala2(valorObra).subtract(escala2(recebido));
        return saldo.signum() < 0 ? ZERO : saldo;
    }

    /** Vencida quando a data é anterior a hoje; sem data nunca está vencida. */
    public static boolean vencido(LocalDate vencimento, LocalDate hoje) {
        return vencimento != null && vencimento.isBefore(hoje);
    }

    /** Entrada = valor x percentual, 2 casas {@code HALF_UP}; restante = valor menos a entrada. */
    public static Parcelas parcelasPadrao(BigDecimal valorObra, int percentualEntrada) {
        BigDecimal valor = escala2(valorObra);
        BigDecimal entrada = valor.multiply(BigDecimal.valueOf(percentualEntrada)).divide(CEM, 2, RoundingMode.HALF_UP);
        return new Parcelas(entrada, valor.subtract(entrada));
    }

    /** Seis meses em ordem cronológica terminando em {@code atual}; mês sem receita fica com zero. */
    public static List<ReceitaMes> receitaMensal(YearMonth atual, Map<YearMonth, BigDecimal> somas) {
        List<ReceitaMes> meses = new ArrayList<>();
        for (int i = MESES_DO_GRAFICO - 1; i >= 0; i--) {
            YearMonth mes = atual.minusMonths(i);
            meses.add(new ReceitaMes(mes, escala2(somas.get(mes))));
        }
        return meses;
    }
}
