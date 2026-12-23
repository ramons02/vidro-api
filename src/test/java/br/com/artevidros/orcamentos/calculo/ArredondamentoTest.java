package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.Arredondamento;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-10 (T002): arredondamento HALF_UP, nunca bancário. FR-003. */
class ArredondamentoTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void area4ArredondaMeioParaCima() {
        assertThat(Arredondamento.area4(d("1.00005"))).isEqualTo(d("1.0001"));
        assertThat(Arredondamento.area4(d("1.00015"))).isEqualTo(d("1.0002"));
        assertThat(Arredondamento.area4(d("0.699678"))).isEqualTo(d("0.6997"));
        assertThat(Arredondamento.area4(d("1.010025"))).isEqualTo(d("1.0100"));
        assertThat(Arredondamento.area4(d("0.000001"))).isEqualTo(d("0.0000"));
    }

    @Test
    void dinheiro2ArredondaMeioParaCima() {
        assertThat(Arredondamento.dinheiro2(d("152.0050"))).isEqualTo(d("152.01"));
        assertThat(Arredondamento.dinheiro2(d("314.8650"))).isEqualTo(d("314.87"));
        assertThat(Arredondamento.dinheiro2(d("5.472"))).isEqualTo(d("5.47"));
        assertThat(Arredondamento.dinheiro2(d("2.675"))).isEqualTo(d("2.68"));
        assertThat(Arredondamento.dinheiro2(d("0.005"))).isEqualTo(d("0.01"));
    }

    @Test
    void casosDaHu11() {
        assertThat(Arredondamento.area4(d("0.024025"))).isEqualTo(d("0.0240"));
        assertThat(Arredondamento.area4(d("1.811187"))).isEqualTo(d("1.8112"));
        assertThat(Arredondamento.dinheiro2(d("1.545"))).isEqualTo(d("1.55"));
        assertThat(Arredondamento.dinheiro2(d("43.469"))).isEqualTo(d("43.47"));
        assertThat(Arredondamento.dinheiro2(d("434.688"))).isEqualTo(d("434.69"));
    }

    @Test
    void meia1ArredondaMeioParaCima() {
        assertThat(Arredondamento.meia1(d("53.25"))).isEqualTo(d("53.3"));
        assertThat(Arredondamento.meia1(d("36.3333"))).isEqualTo(d("36.3"));
        assertThat(Arredondamento.meia1(d("0.05"))).isEqualTo(d("0.1"));
        assertThat(Arredondamento.meia1(d("2.25"))).isEqualTo(d("2.3"));
    }

    @Test
    void resultadoTemAEscalaDaFuncao() {
        assertThat(Arredondamento.area4(d("2")).scale()).isEqualTo(4);
        assertThat(Arredondamento.dinheiro2(d("2")).scale()).isEqualTo(2);
        assertThat(Arredondamento.meia1(d("2")).scale()).isEqualTo(1);
    }

    @Test
    void numerosNegativosArredondamAfastandoDoZero() {
        assertThat(Arredondamento.meia1(d("-53.25"))).isEqualTo(d("-53.3"));
    }
}
