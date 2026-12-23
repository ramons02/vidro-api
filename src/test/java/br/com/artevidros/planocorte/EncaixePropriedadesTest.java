package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.planocorte.EncaixeBarrasService;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.Barra;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.Resultado;
import java.math.BigDecimal;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** HU-17 (T006): uso mais sobra igual à barra e conservação do número de peças. SC-004. */
class EncaixePropriedadesTest {

    @Test
    void usoMaisSobraIgualABarraEPecasConservadas() {
        Random sorteio = new Random(17);
        for (int rodada = 0; rodada < 200; rodada++) {
            PecasTeste.Lista l = PecasTeste.lista();
            int total = 1 + sorteio.nextInt(40);
            for (int i = 0; i < total; i++) {
                String perfil = sorteio.nextBoolean() ? "Montante A" : "Travessa A";
                l.add(perfil, 1, BigDecimal.valueOf(100 + sorteio.nextInt(5900), 1).toPlainString());
            }
            BigDecimal barra = BigDecimal.valueOf(3000 + sorteio.nextInt(9000), 1);
            BigDecimal serra = BigDecimal.valueOf(sorteio.nextInt(11), 1);
            Resultado r = EncaixeBarrasService.encaixar(l.pecas(), barra, serra);
            int distribuidas = r.foraDaBarra().size();
            for (var g : r.grupos()) {
                for (Barra b : g.barras()) {
                    assertThat(b.usadoCm().add(b.sobraCm())).isEqualByComparingTo(barra);
                    assertThat(b.sobraCm().signum()).isGreaterThanOrEqualTo(0);
                    distribuidas += b.pecas().size();
                }
            }
            assertThat(distribuidas).isEqualTo(total);
        }
    }
}
