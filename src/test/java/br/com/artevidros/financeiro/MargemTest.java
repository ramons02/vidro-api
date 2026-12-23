package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-19 (T004): margem nula sem receitas, negativa com prejuízo e arredondada a 1 casa HALF_UP. FR-002. */
class MargemTest {

    private static BigDecimal margem(String lucro, String receitas) {
        return ResumoFinanceiroCalculator.margemPercentual(new BigDecimal(lucro), new BigDecimal(receitas));
    }

    @Test
    void receitasZeroResultaEmMargemNula() {
        assertThat(margem("0.00", "0.00")).isNull();
        assertThat(margem("-100.00", "0")).isNull();
    }

    @Test
    void lucroNegativoGeraMargemNegativa() {
        assertThat(margem("-150.00", "2300.00")).isEqualTo(new BigDecimal("-6.5"));
        assertThat(margem("-125.00", "1000.00")).isEqualTo(new BigDecimal("-12.5"));
    }

    @Test
    void arredondaMeioParaCima() {
        // 1/8 = 12,5% exato; 1/16 = 6,25% vira 6,3
        assertThat(margem("1.00", "16.00")).isEqualTo(new BigDecimal("6.3"));
        assertThat(margem("1.00", "8.00")).isEqualTo(new BigDecimal("12.5"));
        assertThat(margem("1.00", "3.00")).isEqualTo(new BigDecimal("33.3"));
    }

    @Test
    void lucroZeroComReceitasDaMargemZero() {
        assertThat(margem("0.00", "100.00")).isEqualTo(new BigDecimal("0.0"));
    }
}
