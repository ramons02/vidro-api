package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-20 (T014): cliente ou orçamento desativado não esconde o compromisso. FR-013. */
class AgendamentoDesativadoTest extends AgendamentoTesteBase {

    @Test
    void clienteDesativadoDepoisNaoEscondeOCompromisso() throws Exception {
        long id = marcar("2026-12-24", "14:00");
        jdbc.update("UPDATE clientes SET ativo = false WHERE id = ?", clienteId);
        var l = listar("");
        assertThat(l).hasSize(1);
        assertThat(l.get(0).get("cliente").get("nome").asString()).isEqualTo("Maria Fernandes");
        assertThat(proximos("")).hasSize(1);
        assertThat(status(editarBruto(id, corpoAg("MEDICAO", clienteId, null, "2026-12-24", "16:00", ENDERECO, null))))
                .isEqualTo(200);
    }

    @Test
    void orcamentoDesativadoDepoisNaoEscondeOCompromisso() throws Exception {
        long orc = aprovadoReferencia();
        criarBruto("MEDICAO", clienteId, orc, "2026-12-24", "14:00");
        jdbc.update("UPDATE orcamentos SET ativo = false WHERE id = ?", orc);
        var l = listar("");
        assertThat(l).hasSize(1);
        assertThat(l.get(0).get("orcamento").get("id").asLong()).isEqualTo(orc);
        assertThat(listar("?orcamentoId=" + orc)).hasSize(1);
    }
}
