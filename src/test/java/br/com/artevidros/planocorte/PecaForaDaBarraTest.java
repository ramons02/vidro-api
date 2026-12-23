package br.com.artevidros.planocorte;

import static br.com.artevidros.planocorte.PecasTeste.BARRA;
import static br.com.artevidros.planocorte.PecasTeste.SERRA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.planocorte.EncaixeBarrasService;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.Resultado;
import org.junit.jupiter.api.Test;

/** HU-17 (T007): peça maior que a barra fica fora das barras. FR-008. */
class PecaForaDaBarraTest {

    @Test
    void pecaMaiorQueABarraNaoEhEncaixada() {
        Resultado r = EncaixeBarrasService.encaixar(
                PecasTeste.lista().add("Montante X", 1, "700.0").add("Montante X", 2, "100.0").pecas(), BARRA, SERRA);
        assertThat(PecasTeste.medidas(r.foraDaBarra())).containsExactly("700.0");
        assertThat(r.grupos().get(0).barras()).hasSize(1);
        assertThat(r.grupos().get(0).barras().get(0).pecas()).hasSize(2);
    }

    @Test
    void pecaIgualABarraCabeSozinha() {
        Resultado r = EncaixeBarrasService.encaixar(PecasTeste.lista().add("Montante X", 1, "600.0").pecas(), BARRA, SERRA);
        assertThat(r.foraDaBarra()).isEmpty();
        assertThat(r.grupos().get(0).barras().get(0).sobraCm()).isEqualByComparingTo("0.0");
    }
}
