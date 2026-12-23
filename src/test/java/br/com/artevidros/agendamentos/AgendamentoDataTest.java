package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-20 (T004): data anterior a hoje, hora inválida e edição de compromisso passado. FR-003. */
class AgendamentoDataTest extends AgendamentoTesteBase {

    @Test
    void dataAnteriorAHojeERecusada() throws Exception {
        MvcResult r = criarBruto("MEDICAO", clienteId, null, "2026-12-22", "14:00");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A data não pode ser anterior a hoje.");
        assertThat(total()).isZero();
    }

    @Test
    void hojeEAceitoMesmoComHoraJaPassada() throws Exception {
        assertThat(status(criarBruto("MEDICAO", clienteId, null, "2026-12-23", "08:00"))).isEqualTo(201);
    }

    @Test
    void horaInvalidaERecusada() throws Exception {
        for (String hora : new String[] {"25:00", "14:60", "9:00", "14h", "abc", "24:00"}) {
            MvcResult r = criarBruto("MEDICAO", clienteId, null, "2026-12-24", hora);
            assertThat(status(r)).as(hora).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe uma hora válida.");
        }
        assertThat(total()).isZero();
    }

    @Test
    void edicaoDeCompromissoPassadoSemMudarADataEPermitida() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        fixar(AGORA.plusDays(5));
        MvcResult r = editarBruto(id, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "15:30", ENDERECO, "Nova hora"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("hora").asString()).isEqualTo("15:30");
    }

    @Test
    void mudarADataParaOPassadoERecusadoNaEdicao() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        MvcResult r = editarBruto(id, corpoAg("MEDICAO", clienteId, null, "2026-12-20", "14:00", ENDERECO, null));
        assertThat(status(r)).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT data::text FROM agendamentos WHERE id = ?", String.class, id))
                .isEqualTo("2026-12-24");
    }
}
