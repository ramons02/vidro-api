package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-20 (T013): consulta por orçamento, sem filtro de data. FR-009 e CA-5. */
class AgendamentoPorOrcamentoTest extends AgendamentoTesteBase {

    @Test
    void devolveSoOsCompromissosDoOrcamentoSemFiltroDeData() throws Exception {
        long orc = aprovadoReferencia();
        long outroOrc = aprovadoReferencia();
        long passado = corpo(criarBruto("MEDICAO", clienteId, orc, "2026-12-23", "08:00")).get("dados").get("id").asLong();
        jdbc.update("UPDATE agendamentos SET data = '2026-12-01' WHERE id = ?", passado);
        long futuro = corpo(criarBruto("INSTALACAO", clienteId, orc, "2026-12-30", "08:00")).get("dados").get("id").asLong();
        criarBruto("MEDICAO", clienteId, outroOrc, "2026-12-25", "08:00");
        marcar("2026-12-26", "08:00");
        JsonNode l = listar("?orcamentoId=" + orc);
        assertThat(l).hasSize(2);
        assertThat(l.get(0).get("id").asLong()).isEqualTo(passado);
        assertThat(l.get(1).get("id").asLong()).isEqualTo(futuro);
        assertThat(l.get(1).get("tipo").asString()).isEqualTo("INSTALACAO");
    }

    @Test
    void canceladosSoComIncluirCancelados() throws Exception {
        long orc = aprovadoReferencia();
        long id = corpo(criarBruto("MEDICAO", clienteId, orc, "2026-12-25", "08:00")).get("dados").get("id").asLong();
        cancelarBruto(id);
        assertThat(listar("?orcamentoId=" + orc)).isEmpty();
        assertThat(listar("?orcamentoId=" + orc + "&incluirCancelados=true")).hasSize(1);
    }
}
