package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-19 (T003): caso de referência do resumo, ao centavo. FR-002, CA-1 e SC-002. */
class ResumoFinanceiroCalculatorTest {

    @Test
    void casoDeReferencia() {
        BigDecimal receitas = new BigDecimal("38450.00");
        BigDecimal despesas = new BigDecimal("21900.00");
        BigDecimal lucro = ResumoFinanceiroCalculator.lucro(receitas, despesas);
        assertThat(lucro).isEqualByComparingTo("16550.00");
        assertThat(lucro.scale()).isEqualTo(2);
        BigDecimal margem = ResumoFinanceiroCalculator.margemPercentual(lucro, receitas);
        assertThat(margem).isEqualTo(new BigDecimal("43.0"));
    }

    @Test
    void somaSemPerdaDeCentavos() {
        BigDecimal lucro = ResumoFinanceiroCalculator.lucro(new BigDecimal("0.30"), new BigDecimal("0.10"));
        assertThat(lucro).isEqualTo(new BigDecimal("0.20"));
    }
}
