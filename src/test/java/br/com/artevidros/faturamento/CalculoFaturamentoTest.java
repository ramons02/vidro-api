package br.com.artevidros.faturamento;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.faturamento.AvisoLimite;
import br.com.artevidros.business.faturamento.CalculoFaturamento;
import br.com.artevidros.business.faturamento.FaturamentoDTO;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** HU-31 (T001): percentual, limiares e excedente. FR-003, FR-004, SC-001. */
class CalculoFaturamentoTest {
    private static final BigDecimal LIMITE = new BigDecimal("81000.00");

    private static FaturamentoDTO calc(String faturamento) {
        return CalculoFaturamento.calcular(2026, new BigDecimal(faturamento), LIMITE, null, 0, BigDecimal.ZERO);
    }

    /** Limiar de 80% de 81.000,00 é 64.800,00; limiar de 100% é 81.000,00. */
    @ParameterizedTest
    @CsvSource({
        "0.00, NENHUM",
        "64799.99, NENHUM",
        "64800.00, ATENCAO",
        "80999.99, ATENCAO",
        "81000.00, ULTRAPASSADO",
        "90000.00, ULTRAPASSADO"
    })
    void avisoPorLimiar(String faturamento, AvisoLimite esperado) {
        assertThat(calc(faturamento).aviso()).isEqualTo(esperado);
    }

    @Test
    void avisoComparaValorExatoENaoOPercentualArredondado() {
        // 64.780,00 / 81.000,00 = 79,975...% e arredonda para 80,0%; ainda nao ha aviso.
        FaturamentoDTO d = calc("64780.00");
        assertThat(d.percentual()).isEqualByComparingTo("80.0");
        assertThat(d.aviso()).isEqualTo(AvisoLimite.NENHUM);
        // 80.995,00 / 81.000,00 = 99,99...% e arredonda para 100,0%; ainda nao e ultrapassado.
        FaturamentoDTO e = calc("80995.00");
        assertThat(e.percentual()).isEqualByComparingTo("100.0");
        assertThat(e.aviso()).isEqualTo(AvisoLimite.ATENCAO);
    }

    @Test
    void percentualUmaCasaHalfUp() {
        // 40.500,00 / 81.000,00 = 50,0%; 27.000,00 = 33,333...% vira 33,3
        assertThat(calc("40500.00").percentual().toPlainString()).isEqualTo("50.0");
        assertThat(calc("27000.00").percentual().toPlainString()).isEqualTo("33.3");
        // 40.545,00 / 81.000 = 50,0555...% -> 50,1 (HALF_UP); 40.522,50 / 81.000 = 50,02777 -> 50,0
        assertThat(calc("40545.00").percentual().toPlainString()).isEqualTo("50.1");
        assertThat(calc("40522.50").percentual().toPlainString()).isEqualTo("50.0");
        // 0,25 de 200,00 = 0,125% vira 0,1
        FaturamentoDTO meio = CalculoFaturamento.calcular(2026, new BigDecimal("0.25"), new BigDecimal("200.00"), null, 0, BigDecimal.ZERO);
        assertThat(meio.percentual().toPlainString()).isEqualTo("0.1");
    }

    @Test
    void faturamentoZeroNaoTemAviso() {
        FaturamentoDTO d = calc("0.00");
        assertThat(d.percentual().toPlainString()).isEqualTo("0.0");
        assertThat(d.restante().toPlainString()).isEqualTo("81000.00");
        assertThat(d.excedente().toPlainString()).isEqualTo("0.00");
        assertThat(d.aviso()).isEqualTo(AvisoLimite.NENHUM);
    }

    @Test
    void acimaDoLimiteRestanteZeroEExcedente() {
        FaturamentoDTO d = calc("85000.50");
        assertThat(d.restante().toPlainString()).isEqualTo("0.00");
        assertThat(d.excedente().toPlainString()).isEqualTo("4000.50");
        assertThat(d.aviso()).isEqualTo(AvisoLimite.ULTRAPASSADO);
        assertThat(d.percentual().toPlainString()).isEqualTo("104.9");
    }

    @Test
    void restanteEhLimiteMenosFaturamento() {
        FaturamentoDTO d = calc("30000.10");
        assertThat(d.restante().toPlainString()).isEqualTo("50999.90");
        assertThat(d.excedente().toPlainString()).isEqualTo("0.00");
    }

    @Test
    void carregaObrasSemDataEOAnoDoLimiteHerdado() {
        FaturamentoDTO d = CalculoFaturamento.calcular(2029, new BigDecimal("1000.00"), new BigDecimal("140000.00"), 2028, 2,
                new BigDecimal("5000.00"));
        assertThat(d.semDataConclusao().quantidade()).isEqualTo(2);
        assertThat(d.semDataConclusao().valor().toPlainString()).isEqualTo("5000.00");
        assertThat(d.limiteHerdadoDe()).isEqualTo(2028);
        assertThat(d.ano()).isEqualTo(2029);
    }
}
