package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-17 (T014): o plano é recalculado a cada abertura, com os itens e parâmetros atuais. FR-011. */
class RecalculoTest extends PlanoCorteTesteBase {

    @Test
    void mudarAPerdaDeSerraRecalculaOPlano() throws Exception {
        long id = aprovadoReferencia();
        assertThat(grupo(plano(id), "Marco Suprema 25", "Branco").get("barras").get(0).get("usadoCm").asString())
                .isEqualTo("520.6");
        assertThat(status(salvarParametrosBruto("600.0", "0.5"))).isEqualTo(200);
        JsonNode p = plano(id);
        assertThat(p.get("perdaSerraCm").asString()).isEqualTo("0.5");
        assertThat(grupo(p, "Marco Suprema 25", "Branco").get("barras").get(0).get("usadoCm").asString()).isEqualTo("521.0");
        assertThat(grupo(p, "Montante Suprema 25", "Branco").get("barras").get(0).get("usadoCm").asString()).isEqualTo("582.0");
    }

    @Test
    void mudarOTamanhoDaBarraRecalculaOPlano() throws Exception {
        long id = aprovadoReferencia();
        assertThat(status(salvarParametrosBruto("1200.0", "0.3"))).isEqualTo(200);
        JsonNode p = plano(id);
        assertThat(p.get("comprimentoBarraCm").asString()).isEqualTo("1200.0");
        assertThat(p.get("totalBarras").asInt()).isEqualTo(3);
    }

    @Test
    void mudarAListaDeCorteRecalculaOPlano() throws Exception {
        long id = aprovadoReferencia();
        assertThat(plano(id).get("totalBarras").asInt()).isEqualTo(5);
        jdbc.update("UPDATE orcamento_item_cortes SET medida_cm = 70.0 WHERE item_id = ? AND perfil LIKE 'Montante%'",
                itensDe(id).get(0));
        JsonNode p = plano(id);
        assertThat(p.get("totalBarras").asInt()).isEqualTo(4);
        assertThat(p.get("totalPerfilMetros").asString()).isEqualTo("16.24");
    }

    @Test
    void nadaEhGuardado() throws Exception {
        long id = aprovadoReferencia();
        plano(id);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_plano_corte", Integer.class)).isZero();
    }
}
