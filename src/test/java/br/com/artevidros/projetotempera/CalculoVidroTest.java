package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.projetotempera.CalculoVidroService;
import br.com.artevidros.business.projetotempera.CalculoVidroService.PecaCalculada;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-16 (T006): medida do vidro por folha para 1, 2, 3 e 4 folhas. FR-003 e SC-002. */
class CalculoVidroTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private static PecaCalculada esquadria(String larg, String alt, int qtd, int folhas, String tresp, String descAlt,
            String folgaL, String folgaA) {
        return CalculoVidroService.esquadria(d(larg), d(alt), qtd, folhas, d(tresp), d(descAlt), d(folgaL), d(folgaA));
    }

    @Test
    void referenciaDeQuatroFolhas() {
        PecaCalculada p = esquadria("200.0", "120.0", 1, 4, "3.0", "4.0", "6.0", "7.0");
        assertThat(p.larguraCm()).isEqualByComparingTo("47.0");
        assertThat(p.alturaCm()).isEqualByComparingTo("109.0");
        assertThat(p.quantidade()).isEqualTo(4);
        assertThat(p.areaM2()).isEqualByComparingTo("2.0492");
        assertThat(p.erro()).isNull();
    }

    @Test
    void umaFolha() {
        PecaCalculada p = esquadria("100.0", "100.0", 1, 1, "0.0", "0.0", "6.0", "7.0");
        assertThat(p.larguraCm()).isEqualByComparingTo("94.0");
        assertThat(p.alturaCm()).isEqualByComparingTo("93.0");
        assertThat(p.quantidade()).isEqualTo(1);
        assertThat(p.areaM2()).isEqualByComparingTo("0.8742");
    }

    @Test
    void duasFolhas() {
        PecaCalculada p = esquadria("150.0", "120.0", 1, 2, "3.0", "4.0", "6.0", "7.0");
        assertThat(p.larguraCm()).isEqualByComparingTo("72.0");
        assertThat(p.alturaCm()).isEqualByComparingTo("109.0");
        assertThat(p.quantidade()).isEqualTo(2);
        assertThat(p.areaM2()).isEqualByComparingTo("1.5696");
    }

    @Test
    void tresFolhas() {
        PecaCalculada p = esquadria("180.0", "100.0", 1, 3, "2.5", "3.0", "5.5", "6.5");
        assertThat(p.larguraCm()).isEqualByComparingTo("57.0");
        assertThat(p.alturaCm()).isEqualByComparingTo("90.5");
        assertThat(p.quantidade()).isEqualTo(3);
        assertThat(p.areaM2()).isEqualByComparingTo("1.54755");
    }
}
