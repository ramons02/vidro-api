package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-20 (T007): conflito de horário avisa sem bloquear. FR-006. */
class AgendamentoConflitoTest extends AgendamentoTesteBase {
    private static final String AVISO = "Já existe compromisso neste horário.";

    @Test
    void mesmoDiaEHoraSalvaEAvisa() throws Exception {
        marcar("2026-12-24", "14:00");
        MvcResult r = criarBruto("INSTALACAO", clienteId, null, "2026-12-24", "14:00");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("dados").get("avisos").get(0).asString()).isEqualTo(AVISO);
        assertThat(total()).isEqualTo(2);
    }

    @Test
    void horaDiferenteNaoAvisa() throws Exception {
        marcar("2026-12-24", "14:00");
        MvcResult r = criarBruto("MEDICAO", clienteId, null, "2026-12-24", "14:01");
        assertThat(corpo(r).get("dados").get("avisos")).isEmpty();
    }

    @Test
    void compromissoCanceladoNaoConta() throws Exception {
        long primeiro = marcar("2026-12-24", "14:00");
        cancelarBruto(primeiro);
        MvcResult r = criarBruto("MEDICAO", clienteId, null, "2026-12-24", "14:00");
        assertThat(corpo(r).get("dados").get("avisos")).isEmpty();
    }

    @Test
    void edicaoNaoConflitaComSiMasAvisaComOutro() throws Exception {
        long a = marcar("2026-12-24", "14:00");
        marcar("2026-12-24", "15:00");
        MvcResult sozinho = editarBruto(a, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "14:00", ENDERECO, "x"));
        assertThat(corpo(sozinho).get("dados").get("avisos")).isEmpty();
        MvcResult choque = editarBruto(a, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "15:00", ENDERECO, null));
        assertThat(status(choque)).isEqualTo(200);
        assertThat(corpo(choque).get("dados").get("avisos").get(0).asString()).isEqualTo(AVISO);
    }
}
