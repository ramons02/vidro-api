package br.com.artevidros.planocorte;

import static br.com.artevidros.planocorte.PecasTeste.BARRA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.planocorte.EncaixeBarrasService;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.Barra;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-17 (T004): ordem decrescente e first-fit (peça pequena volta a preencher barra anterior). FR-004 e CA-3. */
class EncaixeOrdemTest {

    private List<Barra> encaixar(BigDecimal serra, String... medidas) {
        PecasTeste.Lista l = PecasTeste.lista();
        for (String m : medidas) {
            l.add("Montante X", 1, m);
        }
        return EncaixeBarrasService.encaixar(l.pecas(), BARRA, serra).grupos().get(0).barras();
    }

    @Test
    void pecasEntramDaMaiorParaAMenorIndependenteDaEntrada() {
        List<Barra> barras = encaixar(BigDecimal.ZERO, "50.0", "350.0", "200.0", "300.0");
        assertThat(PecasTeste.medidas(barras.get(0).pecas())).containsExactly("350.0", "200.0", "50.0");
        assertThat(PecasTeste.medidas(barras.get(1).pecas())).containsExactly("300.0");
    }

    @Test
    void pecaPequenaPreencheABarraAnteriorComEspaco() {
        List<Barra> barras = encaixar(BigDecimal.ZERO, "400.0", "250.0", "150.0", "100.0");
        assertThat(barras).hasSize(2);
        assertThat(PecasTeste.medidas(barras.get(0).pecas())).containsExactly("400.0", "150.0");
        assertThat(PecasTeste.medidas(barras.get(1).pecas())).containsExactly("250.0", "100.0");
    }

    @Test
    void barraNumeradaEmSequenciaAPartirDeUm() {
        List<Barra> barras = encaixar(BigDecimal.ZERO, "400.0", "400.0", "400.0");
        assertThat(barras).extracting(Barra::numero).containsExactly(1, 2, 3);
    }
}
