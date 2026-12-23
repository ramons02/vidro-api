package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-20 (T005): cliente inexistente ou inativo e orçamento de outro cliente. FR-003. */
class AgendamentoVinculoTest extends AgendamentoTesteBase {

    @Test
    void clienteInexistenteERecusado() throws Exception {
        MvcResult r = criarBruto("MEDICAO", 987654L, null, "2026-12-24", "14:00");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente não encontrado ou inativo.");
    }

    @Test
    void clienteInativoERecusado() throws Exception {
        jdbc.update("UPDATE clientes SET ativo = false WHERE id = ?", clienteId);
        MvcResult r = criarBruto("MEDICAO", clienteId, null, "2026-12-24", "14:00");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente não encontrado ou inativo.");
        assertThat(total()).isZero();
    }

    @Test
    void orcamentoDeOutroClienteERecusado() throws Exception {
        long doutro = obraDe("Outro Cliente", "Janela", "1000.00");
        MvcResult r = criarBruto("MEDICAO", clienteId, doutro, "2026-12-24", "14:00");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O orçamento não é deste cliente.");
        assertThat(total()).isZero();
    }

    @Test
    void orcamentoInexistenteERecusado() throws Exception {
        assertThat(status(criarBruto("MEDICAO", clienteId, 987654L, "2026-12-24", "14:00"))).isEqualTo(422);
    }

    @Test
    void orcamentoDoMesmoClienteEAceitoELigado() throws Exception {
        long orc = aprovadoReferencia();
        MvcResult r = criarBruto("MEDICAO", clienteId, orc, "2026-12-24", "14:00");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("dados").get("orcamento").get("id").asLong()).isEqualTo(orc);
        assertThat(corpo(r).get("dados").get("orcamento").get("numero").asString()).matches("#\\d{4}");
    }
}
