package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-30 (T012): desconto em reais e forma de pagamento no rascunho. FR-006 a FR-009, CA-6 a CA-8. */
class DescontoPagamentoTest extends OrcamentoTesteBase {
    private static final String MSG = "O desconto deve ficar entre R$ 0,00 e o valor do orçamento.";

    @Test
    void orcamentoSemDescontoTemZeroEFormaNula() throws Exception {
        JsonNode o = criarPadrao();
        assertThat(o.get("desconto").asString()).isEqualTo("0.00");
        assertThat(o.get("formaPagamento").isNull()).isTrue();
        assertThat(o.get("dataConclusao").isNull()).isTrue();
        assertThat(o.get("valorTotal").asString()).isEqualTo("996.36");
    }

    @Test
    void criaComDescontoEFormaETotalLiquido() throws Exception {
        JsonNode o = criar(corpoOrcamento(clienteId, "Box", "\"desconto\":\"100.00\",\"formaPagamento\":\"PIX\"", umItem()));
        assertThat(o.get("valorItens").asString()).isEqualTo("866.40");
        assertThat(o.get("valorInstalacao").asString()).isEqualTo("129.96");
        assertThat(o.get("desconto").asString()).isEqualTo("100.00");
        assertThat(o.get("valorTotal").asString()).isEqualTo("896.36");
        assertThat(o.get("formaPagamento").asString()).isEqualTo("PIX");
    }

    @Test
    void salvarGravaEAusenteMantemEVazioApagaAForma() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Box", "\"desconto\":\"50.00\",\"formaPagamento\":\"BOLETO\"", umItem()))
                .get("id").asLong();
        // ausentes: mantêm
        JsonNode s = corpo(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoPadrao(), 1))).get("dados");
        assertThat(s.get("desconto").asString()).isEqualTo("50.00");
        assertThat(s.get("formaPagamento").asString()).isEqualTo("BOLETO");
        assertThat(s.get("valorTotal").asString()).isEqualTo("946.36");
        // muda o desconto e apaga a forma
        String novo = corpoOrcamento(clienteId, "Box", "\"desconto\":\"100.00\",\"formaPagamento\":\"\"", umItem());
        JsonNode t = corpo(chamarJson(put("/api/orcamentos/" + id), comVersao(novo, 2))).get("dados");
        assertThat(t.get("desconto").asString()).isEqualTo("100.00");
        assertThat(t.get("formaPagamento").isNull()).isTrue();
        assertThat(t.get("valorTotal").asString()).isEqualTo("896.36");
        JsonNode lido = corpo(chamar(get("/api/orcamentos/" + id))).get("dados");
        assertThat(lido.get("valorTotal").asString()).isEqualTo("896.36");
    }

    @Test
    void descontoForaDaFaixaRecebe400ComAMensagem() throws Exception {
        for (String ruim : new String[] {"-1", "-0.01", "996.37", "10.005", "abc", "1e2", "1,5", ""}) {
            MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", "\"desconto\":\"" + ruim + "\"", umItem()));
            assertThat(status(r)).as("desconto " + ruim).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG);
            assertThat(corpo(r).get("erros").get(0).get("campo").asString()).isEqualTo("desconto");
        }
    }

    @Test
    void descontoIgualAoSubtotalDaTotalZero() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", "\"desconto\":\"996.36\"", umItem()));
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("dados").get("valorTotal").asString()).isEqualTo("0.00");
    }

    @Test
    void itensQueReduzemOSubtotalRecusamODescontoGravado() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Box", "\"desconto\":\"900.00\"", umItem())).get("id").asLong();
        String pequeno = item(vidroId, "10.0", "10.0", 1);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box", null, pequeno), 1));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG);
        assertThat(jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void formaDePagamentoInvalidaRecebe400() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", "\"formaPagamento\":\"CHEQUE\"", umItem()));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("erros").get(0).get("campo").asString()).isEqualTo("formaPagamento");
    }

    @Test
    void orcamentoAntigoSemOsCamposContinuaAbrindo() throws Exception {
        long id = criarPadrao().get("id").asLong();
        jdbc.update("UPDATE orcamentos SET desconto = 0, forma_pagamento = NULL WHERE id = ?", id);
        JsonNode o = corpo(chamar(get("/api/orcamentos/" + id))).get("dados");
        assertThat(o.get("desconto").asString()).isEqualTo("0.00");
        assertThat(o.get("valorTotal").asString()).isEqualTo("996.36");
    }
}
