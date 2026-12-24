package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-23 (T006): banco sem dados devolve zeros e listas vazias. FR-010, CA-1. */
class ResumoVazioTest extends InicioTesteBase {

    @Test
    void indicadoresZeradosEListasVazias() throws Exception {
        JsonNode d = inicio();
        assertThat(d.get("indicadores").get("aprovadoNoMes").asString()).isEqualTo("0.00");
        assertThat(d.get("indicadores").get("aReceber").asString()).isEqualTo("0.00");
        assertThat(d.get("indicadores").get("orcamentosAbertos").asInt()).isZero();
        assertThat(d.get("indicadores").get("obrasEmAndamento").asInt()).isZero();
        assertThat(d.get("ultimosOrcamentos").isArray()).isTrue();
        assertThat(d.get("ultimosOrcamentos")).isEmpty();
        assertThat(d.get("proximosCompromissos").isArray()).isTrue();
        assertThat(d.get("proximosCompromissos")).isEmpty();
    }
}
