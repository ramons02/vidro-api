package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator;
import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator.ReceitaMes;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** HU-19 (T006): seis meses cronológicos, zero nos meses sem receita, virada de ano. FR-003 e CA-2. */
class ReceitaMensalTest {

    @Test
    void seisMesesEmOrdemComZeroNosVazios() {
        Map<YearMonth, BigDecimal> somas = Map.of(YearMonth.of(2026, 12), new BigDecimal("9000.00"),
                YearMonth.of(2026, 7), new BigDecimal("4000.00"));
        List<ReceitaMes> meses = ResumoFinanceiroCalculator.receitaMensal(YearMonth.of(2026, 12), somas);
        assertThat(meses).extracting(ReceitaMes::mes).containsExactly(YearMonth.of(2026, 7), YearMonth.of(2026, 8),
                YearMonth.of(2026, 9), YearMonth.of(2026, 10), YearMonth.of(2026, 11), YearMonth.of(2026, 12));
        assertThat(meses).extracting(m -> m.receita().toPlainString())
                .containsExactly("4000.00", "0.00", "0.00", "0.00", "0.00", "9000.00");
    }

    @Test
    void viradaDeAno() {
        List<ReceitaMes> meses = ResumoFinanceiroCalculator.receitaMensal(YearMonth.of(2027, 2), Map.of());
        assertThat(meses).extracting(ReceitaMes::mes).containsExactly(YearMonth.of(2026, 9), YearMonth.of(2026, 10),
                YearMonth.of(2026, 11), YearMonth.of(2026, 12), YearMonth.of(2027, 1), YearMonth.of(2027, 2));
    }
}
