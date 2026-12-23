package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T011): edição de orçamento que não é mais rascunho e cliente removido. FR-015. */
class RejeicaoTest extends SincronizacaoTesteBase {

    @Test
    void orcamentoEnviadoRejeitaAEdicao() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-60), "Enviado").get("orcamentoId").asLong();
        jdbc.update("UPDATE orcamentos SET status = 'ENVIADO', enviado_em = now(), valido_ate = current_date + 15,"
                + " congelado_em = now() WHERE id = ?", id);
        JsonNode r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-1), null,
                dadosOrcamento("Tentativa")));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isEqualTo("Este orçamento já foi enviado e não pode mais ser editado.");
        assertThat(descricaoDe(id)).isEqualTo("Enviado");
    }

    @Test
    void orcamentoCongeladoRejeitaMesmoComoRascunho() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-60), "Congelado").get("orcamentoId").asLong();
        jdbc.update("UPDATE orcamentos SET congelado_em = now() WHERE id = ?", id);
        JsonNode r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-1), null,
                dadosOrcamento("Tentativa")));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
    }

    @Test
    void orcamentoInexistenteEhRejeitado() throws Exception {
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, 987654L, 1, em(-1), null,
                dadosOrcamento("Fantasma")));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void clienteRemovidoRejeitaACriacao() throws Exception {
        long removido = cadastrarCliente("Cliente que sumiu");
        jdbc.update("DELETE FROM clientes WHERE id = ?", removido);
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-1), null, corpoOrcamento(removido, "Sem cliente", null, umItem())));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isEqualTo("Cliente não encontrado.");
        assertThat(contar("orcamentos")).isZero();
    }

    @Test
    void clienteRemovidoRejeitaAEdicao() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-60), "Original").get("orcamentoId").asLong();
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-1), null,
                corpoOrcamento(987654L, "Cliente inexistente", null, umItem())));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isEqualTo("Cliente não encontrado.");
    }

    @Test
    void dadosInvalidosRejeitamComAMensagemDoCampo() throws Exception {
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-1), null, corpoOrcamento(clienteId, "Sem itens", null)));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isNotBlank();
    }

    @Test
    void semDadosEhRejeitada() throws Exception {
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-1), null, null));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isEqualTo("Dados da operação inválidos.");
    }
}
