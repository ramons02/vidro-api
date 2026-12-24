package br.com.artevidros.planocorte;

import static br.com.artevidros.planocorte.PecasTeste.BARRA;
import static br.com.artevidros.planocorte.PecasTeste.SERRA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.planocorte.EncaixeBarrasService;
import br.com.artevidros.business.planocorte.PecaCorte;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-17 (T008): determinismo e desempate pela ordem do item e da peça. FR-010. */
class EncaixeDeterminismoTest {

    private List<PecaCorte> entrada() {
        return PecasTeste.lista().add(11, "Montante X", "Branco", 3, "250.0").add(12, "Montante X", "Branco", 3, "250.0")
                .add(11, "Montante X", "Branco", 2, "90.0").pecas();
    }

    @Test
    void mesmaEntradaGeraSempreAsMesmasBarras() {
        var a = EncaixeBarrasService.encaixar(entrada(), BARRA, SERRA);
        var b = EncaixeBarrasService.encaixar(entrada(), BARRA, SERRA);
        assertThat(a).isEqualTo(b);
    }

    @Test
    void empateDeMedidasSegueAOrdemDaPeca() {
        var barras = EncaixeBarrasService.encaixar(entrada(), BARRA, SERRA).grupos().get(0).barras();
        List<Integer> ordens = new ArrayList<>();
        barras.forEach(b -> b.pecas().stream().filter(p -> p.medidaCm().intValue() == 250)
                .forEach(p -> ordens.add(p.ordem())));
        assertThat(ordens).containsExactly(0, 1, 2, 3, 4, 5).doesNotHaveDuplicates();
    }

    @Test
    void ordemDeChegadaDaListaNaoMudaOResultado() {
        List<PecaCorte> embaralhada = new ArrayList<>(entrada());
        Collections.reverse(embaralhada);
        assertThat(EncaixeBarrasService.encaixar(embaralhada, BARRA, SERRA))
                .isEqualTo(EncaixeBarrasService.encaixar(entrada(), BARRA, SERRA));
    }
}
