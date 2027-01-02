package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-36 (T020): a proposta descreve o que foi escolhido. FR-008. */
class ProdutoNaPropostaTest extends PropostaTesteBase {

    @Test
    void itemComProdutoEItemSemProduto() throws Exception {
        String janela = umItem().replace("}",
                ",\"produto\":\"JANELA\",\"modeloPeca\":\"janela-correr\",\"folhas\":4,\"corFerragem\":\"PRETO\"}");
        long id = criar(corpoOrcamento(clienteId, "Janela", null, janela, umItem())).get("id").asLong();
        JsonNode itens = corpo(propostaBruta(id)).get("dados").get("itens");
        assertThat(itens.get(0).get("descricao").asString()).isEqualTo("Janela de correr, 4 folhas, ferragens pretas");
        assertThat(itens.get(0).get("detalhe").asString()).startsWith("vidro Temperado incolor 8mm, ").endsWith("1 un");
        assertThat(itens.get(1).get("descricao").asString()).isEqualTo("Vidro Temperado incolor 8mm");
    }
}
