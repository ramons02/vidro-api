package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-20 (T012): próximos a partir de agora, limite padrão 3 e máximo 20. FR-008 e CA-4. */
class AgendamentoProximosTest extends AgendamentoTesteBase {

    @Test
    void horaDeHojeJaPassadaFicaFora() throws Exception {
        marcar("2026-12-23", "09:59");
        long agora = marcar("2026-12-23", "10:00");
        long depois = marcar("2026-12-23", "15:00");
        JsonNode p = proximos("");
        assertThat(p).hasSize(2);
        assertThat(p.get(0).get("id").asLong()).isEqualTo(agora);
        assertThat(p.get(1).get("id").asLong()).isEqualTo(depois);
    }

    @Test
    void usaOMinutoAtualSemSegundos() throws Exception {
        fixar(LocalDateTime.of(2026, 12, 23, 10, 0, 45));
        long id = marcar("2026-12-23", "10:00");
        assertThat(proximos("").get(0).get("id").asLong()).isEqualTo(id);
    }

    @Test
    void limitePadraoEDeTresEMaximoDeVinte() throws Exception {
        for (int i = 0; i < 25; i++) {
            marcar("2026-12-24", String.format("%02d:00", i % 24));
        }
        assertThat(proximos("")).hasSize(3);
        assertThat(proximos("?limite=5")).hasSize(5);
        assertThat(proximos("?limite=100")).hasSize(20);
    }

    @Test
    void ordenaPorDataHoraEId() throws Exception {
        long c = marcar("2026-12-26", "09:00");
        long a = marcar("2026-12-23", "11:00");
        long b = marcar("2026-12-24", "08:00");
        JsonNode p = proximos("?limite=10");
        assertThat(p.get(0).get("id").asLong()).isEqualTo(a);
        assertThat(p.get(1).get("id").asLong()).isEqualTo(b);
        assertThat(p.get(2).get("id").asLong()).isEqualTo(c);
    }

    @Test
    void usaOFusoDeSaoPauloNaViradaDoDia() throws Exception {
        fixar(LocalDateTime.of(2026, 12, 23, 23, 30));
        marcar("2026-12-23", "23:00");
        long amanha = marcar("2026-12-24", "00:30");
        JsonNode p = proximos("");
        assertThat(p).hasSize(1);
        assertThat(p.get(0).get("id").asLong()).isEqualTo(amanha);
    }
}
