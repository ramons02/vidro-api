package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-23 (T005): no máximo 3, futuros, em ordem, sem cancelados nem passados. FR-007, CA-4. */
class ProximosCompromissosTest extends InicioTesteBase {

    @Test
    void trazTresFuturosEmOrdemSemPassadosNemCancelados() throws Exception {
        marcar("2026-12-23", "09:00");
        long cancelado = marcar("2026-12-23", "11:00");
        cancelarBruto(cancelado);
        long a = marcar("2026-12-23", "14:00");
        long b = marcar("2026-12-24", "08:30");
        long c = marcar("2026-12-26", "09:00");
        marcar("2026-12-30", "09:00");
        JsonNode p = inicio().get("proximosCompromissos");
        assertThat(p).hasSize(3);
        assertThat(p.get(0).get("id").asLong()).isEqualTo(a);
        assertThat(p.get(1).get("id").asLong()).isEqualTo(b);
        assertThat(p.get(2).get("id").asLong()).isEqualTo(c);
    }

    @Test
    void trazTipoClienteEDataHoraComFuso() throws Exception {
        marcar("2026-12-23", "14:00");
        JsonNode p = inicio().get("proximosCompromissos").get(0);
        assertThat(p.get("tipo").asString()).isEqualTo("MEDICAO");
        assertThat(p.get("clienteNome").asString()).isEqualTo("Maria Fernandes");
        assertThat(p.get("dataHora").asString()).isEqualTo("2026-12-23T14:00:00-03:00");
    }
}
