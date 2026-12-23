package br.com.artevidros.listacompras;

import static br.com.artevidros.listacompras.CompraTeste.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-26 (T007): vidro em m² arredondado para cima com 2 casas. FR-003 e CA-3. */
class VidrosAreaTest {
    private final CompraTeste c = new CompraTeste();

    @Test
    void arredondaParaCimaEmDuasCasas() {
        assertThat(linha(c.calcular(false, vidro(31, "3.6492")), "Temperado incolor 8mm").necessario())
                .isEqualByComparingTo("3.65");
        assertThat(linha(c.calcular(false, vidro(31, "3.6401")), "Temperado incolor 8mm").necessario())
                .isEqualByComparingTo("3.65");
        assertThat(linha(c.calcular(false, vidro(31, "3.6400")), "Temperado incolor 8mm").necessario())
                .isEqualByComparingTo("3.64");
        assertThat(linha(c.calcular(false, vidro(31, "0.0001")), "Temperado incolor 8mm").necessario())
                .isEqualByComparingTo("0.01");
    }

    @Test
    void somaAsAreasDoMesmoMaterialAntesDeArredondar() {
        var i = linha(c.calcular(false, vidro(31, "2.0492"), vidro(31, "1.6000")), "Temperado incolor 8mm");
        assertThat(i.necessario()).isEqualByComparingTo("3.65");
        assertThat(i.subtotal()).isEqualByComparingTo("1387.00");
    }
}
