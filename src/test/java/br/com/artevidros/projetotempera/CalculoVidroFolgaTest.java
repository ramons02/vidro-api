package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.projetotempera.CalculoVidroService;
import br.com.artevidros.business.projetotempera.CalculoVidroService.PecaCalculada;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-16 (T008): folga zero e folga maior que a folha. FR-003. */
class CalculoVidroFolgaTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void folgaZeroDeixaOVidroIgualAFolha() {
        PecaCalculada p = CalculoVidroService.esquadria(d("200.0"), d("120.0"), 1, 4, d("3.0"), d("4.0"), d("0.0"),
                d("0.0"));
        assertThat(p.larguraCm()).isEqualByComparingTo("53.0");
        assertThat(p.alturaCm()).isEqualByComparingTo("116.0");
        assertThat(p.erro()).isNull();
    }

    @Test
    void folgaMaiorQueAFolhaGeraErroESemArea() {
        PecaCalculada p = CalculoVidroService.esquadria(d("200.0"), d("120.0"), 1, 4, d("3.0"), d("4.0"), d("60.0"),
                d("7.0"));
        assertThat(p.erro()).isEqualTo("Folga maior que a folha");
        assertThat(p.areaM2()).isEqualByComparingTo("0");
    }

    @Test
    void folgaIgualAFolhaTambemEErro() {
        PecaCalculada p = CalculoVidroService.esquadria(d("200.0"), d("120.0"), 1, 4, d("3.0"), d("4.0"), d("53.0"),
                d("7.0"));
        assertThat(p.erro()).isEqualTo("Folga maior que a folha");
    }

    @Test
    void folgaMaiorQueAAlturaGeraErro() {
        PecaCalculada p = CalculoVidroService.esquadria(d("200.0"), d("120.0"), 1, 4, d("3.0"), d("4.0"), d("6.0"),
                d("116.5"));
        assertThat(p.erro()).isEqualTo("Folga maior que a folha");
    }
}
