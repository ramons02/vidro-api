package br.com.artevidros.planocorte;

import static br.com.artevidros.planocorte.PecasTeste.BARRA;
import static br.com.artevidros.planocorte.PecasTeste.SERRA;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.planocorte.EncaixeBarrasService;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.GrupoEncaixe;
import br.com.artevidros.business.planocorte.EncaixeBarrasService.Resultado;
import org.junit.jupiter.api.Test;

/** HU-17 (T003): caso de referência, vão 200 x 120, 4 folhas, Suprema 25. FR-004, CA-3 e SC-002. */
class EncaixeBarrasTest {

    private Resultado referencia() {
        return EncaixeBarrasService.encaixar(PecasTeste.lista()
                .add("Marco Suprema 25", 2, "200.0").add("Marco Suprema 25", 2, "120.0")
                .add("Travessa Suprema 25", 8, "53.0").add("Montante Suprema 25", 8, "116.0").pecas(), BARRA, SERRA);
    }

    @Test
    void marcoFicaEmDuasBarras() {
        GrupoEncaixe marco = referencia().grupos().get(0);
        assertThat(marco.perfil()).isEqualTo("Marco Suprema 25");
        assertThat(marco.barras()).hasSize(2);
        assertThat(marco.barras().get(0).usadoCm()).isEqualByComparingTo("520.6");
        assertThat(marco.barras().get(0).sobraCm()).isEqualByComparingTo("79.4");
        assertThat(PecasTeste.medidas(marco.barras().get(0).pecas())).containsExactly("200.0", "200.0", "120.0");
        assertThat(marco.barras().get(1).usadoCm()).isEqualByComparingTo("120.0");
        assertThat(marco.barras().get(1).sobraCm()).isEqualByComparingTo("480.0");
    }

    @Test
    void travessasCabemEmUmaBarra() {
        GrupoEncaixe travessa = referencia().grupos().get(1);
        assertThat(travessa.barras()).hasSize(1);
        assertThat(travessa.barras().get(0).pecas()).hasSize(8);
        assertThat(travessa.barras().get(0).usadoCm()).isEqualByComparingTo("426.1");
        assertThat(travessa.barras().get(0).sobraCm()).isEqualByComparingTo("173.9");
    }

    @Test
    void montantesFicamEmDuasBarras() {
        GrupoEncaixe montante = referencia().grupos().get(2);
        assertThat(montante.barras()).hasSize(2);
        assertThat(montante.barras().get(0).pecas()).hasSize(5);
        assertThat(montante.barras().get(0).usadoCm()).isEqualByComparingTo("581.2");
        assertThat(montante.barras().get(0).sobraCm()).isEqualByComparingTo("18.8");
        assertThat(montante.barras().get(1).pecas()).hasSize(3);
        assertThat(montante.barras().get(1).usadoCm()).isEqualByComparingTo("348.6");
        assertThat(montante.barras().get(1).sobraCm()).isEqualByComparingTo("251.4");
    }

    @Test
    void totalDeCincoBarrasEUmaSemPecaFora() {
        Resultado r = referencia();
        assertThat(r.grupos().stream().mapToInt(g -> g.barras().size()).sum()).isEqualTo(5);
        assertThat(r.foraDaBarra()).isEmpty();
    }
}
