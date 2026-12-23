package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.projetotempera.CalculoVidroService;
import br.com.artevidros.business.projetotempera.CalculoVidroService.PecaCalculada;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-16 (T009): vidro avulso e quantidade do item maior que 1. FR-002. */
class CalculoVidroAvulsoTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void avulsoUsaAMedidaDoItem() {
        PecaCalculada p = CalculoVidroService.avulso(d("100.0"), d("80.0"), 2);
        assertThat(p.larguraCm()).isEqualByComparingTo("100.0");
        assertThat(p.alturaCm()).isEqualByComparingTo("80.0");
        assertThat(p.quantidade()).isEqualTo(2);
        assertThat(p.areaM2()).isEqualByComparingTo("1.6");
    }

    @Test
    void avulsoComTresPecas() {
        assertThat(CalculoVidroService.avulso(d("120.0"), d("190.0"), 3).areaM2()).isEqualByComparingTo("6.84");
    }

    @Test
    void quantidadeDoItemMultiplicaAsFolhas() {
        PecaCalculada p = CalculoVidroService.esquadria(d("200.0"), d("120.0"), 2, 4, d("3.0"), d("4.0"), d("6.0"),
                d("7.0"));
        assertThat(p.quantidade()).isEqualTo(8);
        assertThat(p.areaM2()).isEqualByComparingTo("4.0984");
    }
}
