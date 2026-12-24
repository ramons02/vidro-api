package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.contratos.EntradaRestante;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-27 (T015): entrada meio para cima, restante por subtração, soma exata. FR-014 e SC-002. */
class EntradaRestanteTest {

    @Test
    void cinquentaPorCento() {
        var r = EntradaRestante.calcular(new BigDecimal("4600.00"), new BigDecimal("50"));
        assertThat(r.entrada()).isEqualByComparingTo("2300.00");
        assertThat(r.restante()).isEqualByComparingTo("2300.00");
    }

    @Test
    void arredondaMeioParaCima() {
        var r = EntradaRestante.calcular(new BigDecimal("0.05"), new BigDecimal("50"));
        assertThat(r.entrada()).isEqualByComparingTo("0.03");
        assertThat(r.restante()).isEqualByComparingTo("0.02");
        var s = EntradaRestante.calcular(new BigDecimal("10.01"), new BigDecimal("33.33"));
        assertThat(s.entrada()).isEqualByComparingTo("3.34");
    }

    @Test
    void zeroECemPorCento() {
        var zero = EntradaRestante.calcular(new BigDecimal("1234.56"), BigDecimal.ZERO);
        assertThat(zero.entrada()).isEqualByComparingTo("0.00");
        assertThat(zero.restante()).isEqualByComparingTo("1234.56");
        var cem = EntradaRestante.calcular(new BigDecimal("1234.56"), new BigDecimal("100"));
        assertThat(cem.entrada()).isEqualByComparingTo("1234.56");
        assertThat(cem.restante()).isEqualByComparingTo("0.00");
    }

    @Test
    void somaSempreOTotalExato() {
        String[] totais = {"0.01", "1.99", "2915.66", "4600.00", "99999.99", "333.33"};
        String[] percentuais = {"0", "0.01", "10", "12.5", "33.33", "50", "66.67", "99.99", "100"};
        for (String t : totais) {
            for (String p : percentuais) {
                var r = EntradaRestante.calcular(new BigDecimal(t), new BigDecimal(p));
                assertThat(r.entrada().add(r.restante())).isEqualByComparingTo(t);
                assertThat(r.entrada().scale()).isEqualTo(2);
                assertThat(r.restante().signum()).isGreaterThanOrEqualTo(0);
            }
        }
    }
}
