package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-17 (T016): GET, PUT válido e valores fora do limite dos parâmetros de corte. FR-007. */
class ParametrosProducaoTest extends PlanoCorteTesteBase {

    @Test
    void getDevolveOsValoresIniciais() throws Exception {
        MvcResult r = chamar(get("/api/parametros-producao"));
        assertThat(status(r)).isEqualTo(200);
        JsonNode d = corpo(r).get("dados");
        assertThat(d.get("comprimentoBarraCm").asString()).isEqualTo("600.0");
        assertThat(d.get("perdaSerraCm").asString()).isEqualTo("0.3");
    }

    @Test
    void putValidoGravaEDevolve() throws Exception {
        MvcResult r = salvarParametrosBruto("550.5", "0.5");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Parâmetros de corte salvos.");
        assertThat(corpo(r).get("dados").get("comprimentoBarraCm").asString()).isEqualTo("550.5");
        JsonNode d = corpo(chamar(get("/api/parametros-producao"))).get("dados");
        assertThat(d.get("perdaSerraCm").asString()).isEqualTo("0.5");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM parametros_producao", Integer.class)).isEqualTo(1);
    }

    @Test
    void aceitaVirgulaELimitesExatos() throws Exception {
        assertThat(status(salvarParametrosBruto("1200", "1"))).isEqualTo(200);
        assertThat(status(salvarParametrosBruto("0,1", "0"))).isEqualTo(200);
        assertThat(corpo(chamar(get("/api/parametros-producao"))).get("dados").get("comprimentoBarraCm").asString())
                .isEqualTo("0.1");
    }

    @Test
    void perdaDeSerraForaDeZeroAUmRecebe400() throws Exception {
        for (String serra : new String[] {"-0.1", "1.1", "1.5", "0.25", "abc", ""}) {
            MvcResult r = salvarParametrosBruto("600.0", serra);
            assertThat(status(r)).as(serra).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A perda de serra deve ficar entre 0 e 1 cm.");
        }
    }

    @Test
    void barraZeroOuAcimaDeMilEDuzentosRecebe400() throws Exception {
        for (String barra : new String[] {"0", "0.0", "-5", "1200.1", "5000", "abc", ""}) {
            MvcResult r = salvarParametrosBruto(barra, "0.3");
            assertThat(status(r)).as(barra).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString())
                    .isEqualTo("O comprimento da barra deve ser maior que zero e no máximo 1.200 cm.");
        }
        assertThat(jdbc.queryForObject("SELECT comprimento_barra_cm FROM parametros_producao", java.math.BigDecimal.class))
                .isEqualByComparingTo("600.0");
    }
}
