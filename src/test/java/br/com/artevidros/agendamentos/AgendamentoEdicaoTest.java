package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-20 (T010): edição de compromisso agendado e recusa de cancelado. FR-004, FR-005 e CA-3. */
class AgendamentoEdicaoTest extends AgendamentoTesteBase {

    @Test
    void editaTodosOsCampos() throws Exception {
        long outro = cadastrarCliente("Outro Cliente");
        long id = marcar("2026-12-24", "14:00");
        MvcResult r = editarBruto(id,
                corpoAg("INSTALACAO", outro, null, "2026-12-28", "09:15", "Av. Brasil, 10", "Portao azul"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Compromisso atualizado.");
        var d = corpo(r).get("dados");
        assertThat(d.get("tipo").asString()).isEqualTo("INSTALACAO");
        assertThat(d.get("cliente").get("id").asLong()).isEqualTo(outro);
        assertThat(d.get("data").asString()).isEqualTo("2026-12-28");
        assertThat(d.get("hora").asString()).isEqualTo("09:15");
        assertThat(d.get("endereco").asString()).isEqualTo("Av. Brasil, 10");
        assertThat(d.get("observacao").asString()).isEqualTo("Portao azul");
        assertThat(listar("").get(0).get("hora").asString()).isEqualTo("09:15");
    }

    @Test
    void editarCanceladoERecusado() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        cancelarBruto(id);
        MvcResult r = editarBruto(id, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "15:00", ENDERECO, null));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Compromisso cancelado não pode ser editado.");
        assertThat(jdbc.queryForObject("SELECT hora::text FROM agendamentos WHERE id = ?", String.class, id))
                .startsWith("14:00");
    }

    @Test
    void editarInexistenteRecebe404() throws Exception {
        MvcResult r = editarBruto(987654L, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "15:00", ENDERECO, null));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Compromisso não encontrado.");
    }

    @Test
    void edicaoInvalidaNaoAlteraORegistro() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        assertThat(status(editarBruto(id, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "99:00", ENDERECO, null))))
                .isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT hora::text FROM agendamentos WHERE id = ?", String.class, id))
                .startsWith("14:00");
    }

    @Test
    void buscaPorIdDevolveOCompromisso() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        var r = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/agendamentos/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("id").asLong()).isEqualTo(id);
        var nao = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/agendamentos/987654"));
        assertThat(status(nao)).isEqualTo(404);
    }
}
