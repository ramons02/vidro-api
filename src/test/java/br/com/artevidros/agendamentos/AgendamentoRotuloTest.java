package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-20 (T009): rótulos HOJE e AMANHA com relógio fixo. FR-007. */
class AgendamentoRotuloTest extends AgendamentoTesteBase {

    @Test
    void hojeAmanhaEDemaisDias() throws Exception {
        marcar("2026-12-23", "14:00");
        marcar("2026-12-24", "08:30");
        marcar("2026-12-25", "10:00");
        JsonNode l = listar("");
        assertThat(l.get(0).get("rotuloDia").asString()).isEqualTo("HOJE");
        assertThat(l.get(1).get("rotuloDia").asString()).isEqualTo("AMANHA");
        assertThat(l.get(2).get("rotuloDia").isNull()).isTrue();
    }

    @Test
    void amanhaNaViradaDoAno() throws Exception {
        fixar(java.time.LocalDateTime.of(2026, 12, 31, 20, 0));
        marcar("2027-01-01", "09:00");
        assertThat(listar("").get(0).get("rotuloDia").asString()).isEqualTo("AMANHA");
    }

    @Test
    void canceladoNaoTemRotulo() throws Exception {
        long id = marcar("2026-12-23", "14:00");
        cancelarBruto(id);
        assertThat(listar("?incluirCancelados=true").get(0).get("rotuloDia").isNull()).isTrue();
    }
}
