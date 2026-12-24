package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-13 (T013): pré-condições do envio. FR-006. */
class PreCondicoesEnvioTest extends PropostaTesteBase {

    private void esperaRecusa(long id, int status, String mensagem) throws Exception {
        MvcResult r = enviarBruto(id);
        assertThat(status(r)).isEqualTo(status);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
    }

    private void continuaRascunhoSemCongelar(long id) {
        var o = jdbc.queryForMap("SELECT status, congelado_em, enviado_em, valido_ate FROM orcamentos WHERE id = ?", id);
        assertThat(o.get("status")).isEqualTo("RASCUNHO");
        assertThat(o.get("congelado_em")).isNull();
        assertThat(o.get("enviado_em")).isNull();
        assertThat(o.get("valido_ate")).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM proposta_links", Integer.class)).isZero();
    }

    @Test
    void totalZeroERecusado() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Zero", null, item(vidroId, "0.1", "0.1", 1))).get("id").asLong();
        esperaRecusa(id, 422, "O orçamento precisa de itens com valor.");
        continuaRascunhoSemCongelar(id);
    }

    @Test
    void semItemAtivoERecusado() throws Exception {
        long id = orcamentoMisto();
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE orcamento_id = ?", id);
        esperaRecusa(id, 422, "O orçamento precisa de itens com valor.");
        continuaRascunhoSemCongelar(id);
    }

    @Test
    void clienteInativoERecusado() throws Exception {
        long id = orcamentoMisto();
        jdbc.update("UPDATE clientes SET ativo = false WHERE id = ?", clienteId);
        esperaRecusa(id, 422, "Cliente inativo. Escolha outro cliente ou reative o cadastro.");
        continuaRascunhoSemCongelar(id);
    }

    @Test
    void clienteSemTelefoneERecusado() throws Exception {
        long id = orcamentoMisto();
        jdbc.update("UPDATE clientes SET telefone_cif = NULL, telefone_idx = NULL WHERE id = ?", clienteId);
        esperaRecusa(id, 422, "O cliente não tem telefone cadastrado.");
        continuaRascunhoSemCongelar(id);
    }

    @Test
    void clienteInativoVemAntesDoTelefone() throws Exception {
        long id = orcamentoMisto();
        jdbc.update("UPDATE clientes SET telefone_cif = NULL, telefone_idx = NULL, ativo = false WHERE id = ?", clienteId);
        esperaRecusa(id, 422, "Cliente inativo. Escolha outro cliente ou reative o cadastro.");
    }

    @Test
    void orcamentoRecusadoNaoEEnviado() throws Exception {
        long id = orcamentoMisto();
        jdbc.update("UPDATE orcamentos SET status = 'RECUSADO', congelado_em = now(), enviado_em = now(), valido_ate = current_date, decidido_em = now(), decidido_por = (SELECT min(id) FROM usuarios) WHERE id = ?", id);
        esperaRecusa(id, 409, "Orçamento recusado não pode ser enviado.");
    }

    @Test
    void orcamentoInexistenteNoServidor() throws Exception {
        esperaRecusa(999999L, 404, "Sincronize o orçamento antes de enviar.");
    }
}
