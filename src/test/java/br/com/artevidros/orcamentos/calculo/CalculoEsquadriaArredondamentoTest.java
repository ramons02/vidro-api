package br.com.artevidros.orcamentos.calculo;

import static br.com.artevidros.orcamentos.calculo.VetoresEsquadria.d;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.CalculoEsquadria;
import br.com.artevidros.business.orcamentos.calculo.ParametrosEsquadria;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-12 (T003): arredondamento das peças a 1 casa, HALF_UP. FR-009. */
class CalculoEsquadriaArredondamentoTest {
    private static final ParametrosEsquadria SUPREMA = new ParametrosEsquadria(3, true, "S", d("38.00"), d("3.0"), d("4.0"));

    @Test
    void travessaComDizimaArredondaPara36e3() {
        // 100 / 3 = 33,333333; mais 3 = 36,333333
        assertThat(CalculoEsquadria.travessa(d("100.0"), 3, d("3.0"))).isEqualTo(d("36.3"));
    }

    @Test
    void travessaNoMeioArredondaParaCimaNaoBancario() {
        // 100,5 / 2 = 50,25; mais 3 = 53,25 vira 53,3 (o bancário daria 53,2)
        assertThat(CalculoEsquadria.travessa(d("100.5"), 2, d("3.0"))).isEqualTo(d("53.3"));
    }

    @Test
    void montanteEAlturaMenosODesconto() {
        assertThat(CalculoEsquadria.montante(d("120.0"), d("4.0"))).isEqualTo(d("116.0"));
        assertThat(CalculoEsquadria.montante(d("100.0"), d("4.5"))).isEqualTo(d("95.5"));
    }

    @Test
    void medidasSaemComUmaCasa() {
        assertThat(CalculoEsquadria.travessa(d("200.0"), 4, d("3.0")).scale()).isEqualTo(1);
        assertThat(CalculoEsquadria.montante(d("120.0"), d("4.0")).scale()).isEqualTo(1);
    }

    @Test
    void metrosDePerfilTemTresCasasEOValorDuas() {
        var r = CalculoEsquadria.calcular(d("100.0"), d("120.0"), 1, SUPREMA, d("380.00"));
        assertThat(r.perfilTotalM()).isEqualTo(new BigDecimal("13.538"));
        assertThat(r.perfilTotalM().scale()).isEqualTo(3);
        assertThat(r.valorPerfil().scale()).isEqualTo(2);
        // 13,538 x 38 = 514,444
        assertThat(r.valorPerfil()).isEqualTo(d("514.44"));
    }

    @Test
    void valorDoPerfilArredondaMeioParaCima() {
        // 1 folha sem trespasse nem desconto: 4 x (1,0 + 1,5) = 10 cm = 0,100 m; a R$ 0,05 por metro dá 0,005, que vira 0,01
        var p = new ParametrosEsquadria(1, false, "X", d("0.05"), d("0.0"), d("0.0"));
        var r = CalculoEsquadria.calcular(d("1.0"), d("1.5"), 1, p, d("1.00"));
        assertThat(r.perfilTotalM()).isEqualTo(new BigDecimal("0.100"));
        assertThat(r.valorPerfil()).isEqualTo(d("0.01"));
    }
}
