package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-13 (T011): conteúdo da folha da proposta. FR-001, FR-015, CA-1. */
class PropostaDtoTest extends PropostaTesteBase {

    @Test
    void folhaDeRascunhoTemTodosOsBlocos() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = propostaBruta(id);
        assertThat(status(r)).isEqualTo(200);
        JsonNode p = corpo(r).get("dados");
        assertThat(p.get("numeroFormatado").asString()).isEqualTo("#0001");
        assertThat(p.get("status").asString()).isEqualTo("RASCUNHO");
        assertThat(p.get("emitidaEm").asString()).isEqualTo(LocalDate.now(ZoneId.of("America/Sao_Paulo")).toString());
        assertThat(p.get("validade").get("dias").asInt()).isEqualTo(15);
        assertThat(p.get("validade").get("validoAte").isNull()).isTrue();
        assertThat(p.get("validade").get("texto").asString()).isEqualTo("válida por 15 dias a partir do envio");
        assertThat(p.get("cliente").get("nome").asString()).isEqualTo("Maria Fernandes");
        assertThat(p.get("descricao").asString()).isEqualTo("Box de banheiro");
        JsonNode itens = p.get("itens");
        assertThat(itens).hasSize(2);
        assertThat(itens.get(0).get("posicao").asInt()).isEqualTo(1);
        assertThat(itens.get(0).get("descricao").asString()).isEqualTo("Vidro Temperado incolor 8mm");
        assertThat(itens.get(0).get("detalhe").asString()).isEqualTo("120,0 x 190,0 cm, 1 un");
        assertThat(itens.get(0).get("valor").asString()).isEqualTo("866.40");
        assertThat(itens.get(1).get("descricao").asString()).isEqualTo("Janela 4 folhas, Suprema 25, Branco");
        assertThat(itens.get(1).get("detalhe").asString()).isEqualTo("Vão 200,0 x 120,0 cm, vidro Temperado incolor 8mm");
        assertThat(itens.get(1).get("valor").asString()).isEqualTo("1668.96");
        assertThat(p.get("valorItens").asString()).isEqualTo("2535.36");
        assertThat(p.get("instalacao").get("percentual").asString()).isEqualTo("15.00");
        assertThat(p.get("instalacao").get("valor").asString()).isEqualTo("380.30");
        assertThat(p.get("valorTotal").asString()).isEqualTo("2915.66");
        assertThat(p.get("assinatura").isNull()).isTrue();
    }

    @Test
    void quantidadeMaiorQueUmApareceNoDetalheDaEsquadria() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Obra", null,
                itemEsquadria(vidroId, "150.0", "100.0", 2, janela4, suprema, corBranco))).get("id").asLong();
        JsonNode item = corpo(propostaBruta(id)).get("dados").get("itens").get(0);
        assertThat(item.get("detalhe").asString()).isEqualTo("Vão 150,0 x 100,0 cm, vidro Temperado incolor 8mm, 2 un");
    }

    @Test
    void naoTrazDadosDeContatoDoCliente() throws Exception {
        long id = orcamentoMisto();
        String bruto = propostaBruta(id).getResponse().getContentAsString();
        assertThat(bruto).doesNotContain("98822", "31988221010", "maria@exemplo.com.br", "Rua das Flores", "Belo Horizonte");
    }

    @Test
    void depoisDoEnvioATextoDaValidadeTrazAData() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        JsonNode p = corpo(propostaBruta(id)).get("dados");
        LocalDate ate = LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(15);
        assertThat(p.get("status").asString()).isEqualTo("ENVIADO");
        assertThat(p.get("validade").get("validoAte").asString()).isEqualTo(ate.toString());
        assertThat(p.get("validade").get("texto").asString())
                .isEqualTo("válida até " + ate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        MvcResult r = propostaBruta(999999L);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }
}
