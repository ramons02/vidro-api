package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.projetotempera.CalculoVidroService;
import br.com.artevidros.business.projetotempera.CalculoVidroService.PecaCalculada;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-16 (T007): divisão não exata, HALF_UP e área total em 2 casas. FR-005 e SC-002. */
class CalculoVidroArredondamentoTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void divisaoNaoExataArredondaParaCima() {
        // 125 / 3 = 41,666667; mais 3,5 = 45,166667 -> 45,2; menos 6 = 39,2
        PecaCalculada p = CalculoVidroService.esquadria(d("125.0"), d("120.0"), 1, 3, d("3.5"), d("4.0"), d("6.0"),
                d("7.0"));
        assertThat(p.larguraCm()).isEqualByComparingTo("39.2");
        assertThat(p.alturaCm()).isEqualByComparingTo("109.0");
    }

    @Test
    void empateNaoUsaArredondamentoBancario() {
        // 201 / 4 = 50,25; mais 3 = 53,25 -> HALF_UP dá 53,3 (o bancário daria 53,2); menos 6 = 47,3
        PecaCalculada p = CalculoVidroService.esquadria(d("201.0"), d("120.0"), 1, 4, d("3.0"), d("4.0"), d("6.0"),
                d("7.0"));
        assertThat(p.larguraCm()).isEqualByComparingTo("47.3");
    }

    @Test
    void areaTotalSomaExatasEArredondaUmaVez() {
        // 2,0492 + 1,6 = 3,6492 -> 3,65; arredondar cada parcela antes daria 2,05 + 1,60 = 3,65 igual,
        // então usa-se um caso em que as duas formas divergem: 0,0049 + 0,0049 = 0,0098 -> 0,01 (e não 0,00)
        assertThat(CalculoVidroService.areaTotal(List.of(d("2.0492"), d("1.6")))).isEqualByComparingTo("3.65");
        assertThat(CalculoVidroService.areaTotal(List.of(d("0.0049"), d("0.0049")))).isEqualByComparingTo("0.01");
        assertThat(CalculoVidroService.areaTotal(List.of(d("0.005")))).isEqualByComparingTo("0.01");
        assertThat(CalculoVidroService.areaTotal(List.of(d("0.0049")))).isEqualByComparingTo("0.00");
        assertThat(CalculoVidroService.areaTotal(List.of())).isEqualByComparingTo("0.00");
    }

    @Test
    void areaPorPecaTemQuatroCasasParaExibicao() {
        assertThat(CalculoVidroService.exibirArea(d("1.54755"))).isEqualByComparingTo("1.5476");
    }
}
