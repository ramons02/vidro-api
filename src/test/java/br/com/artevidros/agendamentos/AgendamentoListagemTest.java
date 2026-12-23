package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-20 (T008): ordem por data, hora e id, de hoje em diante, cancelados e período. FR-001, CA-1 e SC-002. */
class AgendamentoListagemTest extends AgendamentoTesteBase {

    private List<Long> ids(JsonNode lista) {
        List<Long> ids = new ArrayList<>();
        lista.forEach(n -> ids.add(n.get("id").asLong()));
        return ids;
    }

    @Test
    void ordenaPorDataHoraEIdInclusiveComEmpate() throws Exception {
        long c = marcar("2026-12-25", "10:00");
        long a = marcar("2026-12-23", "14:00");
        long d = marcar("2026-12-25", "10:00");
        long b = marcar("2026-12-24", "08:30");
        assertThat(ids(listar(""))).containsExactly(a, b, c, d);
        assertThat(listar("").get(0).get("rotuloDia").asString()).isEqualTo("HOJE");
    }

    @Test
    void ordenaNaViradaDeMesEDeAno() throws Exception {
        fixar(LocalDateTime.of(2026, 12, 30, 9, 0));
        long c = marcar("2027-01-02", "09:00");
        long a = marcar("2026-12-30", "18:00");
        long b = marcar("2026-12-31", "07:00");
        long d = marcar("2027-02-01", "07:00");
        assertThat(ids(listar(""))).containsExactly(a, b, c, d);
    }

    @Test
    void listaSoDeHojeEmDianteESemCanceladosPorPadrao() throws Exception {
        long passado = marcar("2026-12-24", "09:00");
        fixar(LocalDateTime.of(2026, 12, 26, 9, 0));
        long futuro = marcar("2026-12-28", "09:00");
        long cancelado = marcar("2026-12-29", "09:00");
        cancelarBruto(cancelado);
        assertThat(ids(listar(""))).containsExactly(futuro);
        assertThat(ids(listar("?incluirCancelados=true"))).containsExactly(futuro, cancelado);
        JsonNode todos = listar("?incluirCancelados=true");
        assertThat(todos.get(1).get("situacao").asString()).isEqualTo("CANCELADO");
        assertThat(ids(listar("?de=2026-12-24"))).containsExactly(passado, futuro);
    }

    @Test
    void filtraPeriodoEAplicaLimite() throws Exception {
        long a = marcar("2026-12-24", "09:00");
        long b = marcar("2026-12-25", "09:00");
        marcar("2026-12-26", "09:00");
        assertThat(ids(listar("?de=2026-12-24&ate=2026-12-25"))).containsExactly(a, b);
        assertThat(ids(listar("?limite=1"))).containsExactly(a);
    }

    @Test
    void periodoInvalidoRecebe400() throws Exception {
        var r = chamar(get("/api/agendamentos?de=2026-12-30&ate=2026-12-24"));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Período inválido.");
    }

    @Test
    void semCompromissosDevolveListaVazia() throws Exception {
        assertThat(listar("")).isEmpty();
    }
}
