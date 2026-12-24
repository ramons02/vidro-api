package br.com.artevidros.planocorte;

import static br.com.artevidros.planocorte.PecasTeste.BARRA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.planocorte.EncaixeBarrasService;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.Barra;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-17 (T005): limite da perda de serra. FR-004 e FR-007. */
class EncaixeSerraTest {

    private List<Barra> encaixar(String serra, String... medidas) {
        PecasTeste.Lista l = PecasTeste.lista();
        for (String m : medidas) {
            l.add("Montante X", 1, m);
        }
        return EncaixeBarrasService.encaixar(l.pecas(), BARRA, new BigDecimal(serra)).grupos().get(0).barras();
    }

    @Test
    void trezentosETrezentosComSerraVaoParaBarrasSeparadas() {
        assertThat(encaixar("0.3", "300.0", "300.0")).hasSize(2);
    }

    @Test
    void trezentosETrezentosSemSerraCabemNaMesmaBarra() {
        List<Barra> barras = encaixar("0.0", "300.0", "300.0");
        assertThat(barras).hasSize(1);
        assertThat(barras.get(0).usadoCm()).isEqualByComparingTo("600.0");
        assertThat(barras.get(0).sobraCm()).isEqualByComparingTo("0.0");
    }

    @Test
    void usoExatamenteIgualABarraAindaCabe() {
        List<Barra> barras = encaixar("0.3", "300.0", "299.7");
        assertThat(barras).hasSize(1);
        assertThat(barras.get(0).usadoCm()).isEqualByComparingTo("600.0");
    }

    @Test
    void duasPecasDe200OcupamQuatrocentosEVirgulaTres() {
        Barra b = encaixar("0.3", "200.0", "200.0").get(0);
        assertThat(b.usadoCm()).isEqualByComparingTo("400.3");
        assertThat(b.sobraCm()).isEqualByComparingTo("199.7");
    }

    @Test
    void umaPecaSoNaoPagaSerra() {
        Barra b = encaixar("0.3", "116.0").get(0);
        assertThat(b.usadoCm()).isEqualByComparingTo("116.0");
    }
}
