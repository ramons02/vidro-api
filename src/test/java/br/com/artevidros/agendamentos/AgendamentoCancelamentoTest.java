package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-20 (T011): cancelamento mantém o registro, sai de "próximos" e é idempotente. FR-005. */
class AgendamentoCancelamentoTest extends AgendamentoTesteBase {

    @Test
    void cancelaMantendoORegistro() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        MvcResult r = cancelarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Compromisso cancelado.");
        assertThat(corpo(r).get("dados").get("situacao").asString()).isEqualTo("CANCELADO");
        assertThat(total()).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT cancelado_em IS NOT NULL FROM agendamentos WHERE id = ?", Boolean.class, id))
                .isTrue();
        assertThat(listar("")).isEmpty();
        assertThat(proximos("")).isEmpty();
    }

    @Test
    void cancelarDeNovoEIdempotente() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        cancelarBruto(id);
        var antes = jdbc.queryForObject("SELECT cancelado_em FROM agendamentos WHERE id = ?", java.time.OffsetDateTime.class, id);
        assertThat(status(cancelarBruto(id))).isEqualTo(200);
        var depois = jdbc.queryForObject("SELECT cancelado_em FROM agendamentos WHERE id = ?", java.time.OffsetDateTime.class, id);
        assertThat(depois).isEqualTo(antes);
    }

    @Test
    void cancelarInexistenteRecebe404() throws Exception {
        assertThat(status(cancelarBruto(987654L))).isEqualTo(404);
    }
}
