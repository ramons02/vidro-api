package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.PropostaPdfGerador;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-30 (T012 e T014): proposta, PDF e mensagem com o total líquido, desconto e forma de pagamento. FR-009, FR-010. */
class DescontoPropostaTest extends PropostaTesteBase {

    private long comDesconto() throws Exception {
        return criar(corpoOrcamento(clienteId, "Box de banheiro", "\"desconto\":\"100.00\",\"formaPagamento\":\"CARTAO_CREDITO\"",
                umItem(), itemV1())).get("id").asLong();
    }

    @Test
    void propostaMostraDescontoFormaETotalLiquido() throws Exception {
        long id = comDesconto();
        JsonNode p = corpo(propostaBruta(id)).get("dados");
        assertThat(p.get("desconto").asString()).isEqualTo("100.00");
        assertThat(p.get("formaPagamento").asString()).isEqualTo("Cartão de crédito");
        assertThat(p.get("valorTotal").asString()).isEqualTo("2815.66");
        assertThat(p.get("valorItens").asString()).isEqualTo("2535.36");
    }

    @Test
    void pdfEMensagemUsamOTotalLiquido() throws Exception {
        long id = comDesconto();
        JsonNode e = enviar(id);
        assertThat(e.get("mensagem").asString()).contains("no valor de R$ 2.815,66");
        String t = textoDoPdf(pdfBruto(id).getResponse().getContentAsByteArray());
        assertThat(t).contains("Desconto", "R$ 100,00", "R$ 2.815,66", "Forma de pagamento: Cartão de crédito");
    }

    @Test
    void semDescontoNemFormaOPdfNaoTrazAsLinhas() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        String t = textoDoPdf(pdfBruto(id).getResponse().getContentAsByteArray());
        assertThat(t).doesNotContain("Desconto", "Forma de pagamento").contains("R$ 2.915,66");
    }

    @Test
    void geradorMostraAsDuasLinhasSoQuandoHaValor() throws Exception {
        PropostaPdfGerador gerador = new PropostaPdfGerador();
        var base = ExemplosProposta.exemplo(StatusOrcamento.ENVIADO);
        var com = new br.com.artevidros.business.propostas.PropostaDTO(base.numeroFormatado(), base.status(), base.emitidaEm(),
                base.validade(), base.cliente(), base.descricao(), base.itens(), base.valorItens(), base.instalacao(), "15.66",
                "Pix", "2900.00", null);
        String t = textoDoPdf(gerador.gerar(com));
        assertThat(t).contains("Desconto", "R$ 15,66", "Forma de pagamento: Pix", "R$ 2.900,00");
    }

    @Test
    void orcamentoEnviadoNaoAceitaMaisDescontoNemForma() throws Exception {
        long id = comDesconto();
        enviar(id);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id),
                comVersao(corpoOrcamento(clienteId, "Box de banheiro", "\"desconto\":\"0.00\"", umItem(), itemV1()), 1));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento enviado não pode ser alterado.");
        assertThat(jdbc.queryForObject("SELECT desconto FROM orcamentos WHERE id = ?", java.math.BigDecimal.class, id))
                .isEqualByComparingTo("100.00");
    }
}
