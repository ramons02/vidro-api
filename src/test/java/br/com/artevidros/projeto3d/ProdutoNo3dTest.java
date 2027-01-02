package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-36 (T009): o 3D público usa o modelo, as folhas e a cor gravados. FR-007. */
class ProdutoNo3dTest extends Projeto3dTesteBase {

    @Test
    void itemComProdutoLevaModeloFolhasECor() throws Exception {
        String item = umItem().replace("}",
                ",\"produto\":\"JANELA\",\"modeloPeca\":\"janela-correr\",\"folhas\":4,\"corFerragem\":\"PRETO\"}");
        long id = criar(corpoOrcamento(clienteId, "Janela", null, item)).get("id").asLong();
        link(id);
        JsonNode i = corpo(publico(tokenVigente(id))).get("dados").get("itens").get(0);
        assertThat(i.get("tipo").asString()).isEqualTo("VIDRO");
        assertThat(i.get("rotulo").asString()).isEqualTo("Janela de correr");
        assertThat(i.get("modeloPeca").asString()).isEqualTo("janela-correr");
        assertThat(i.get("folhas").asInt()).isEqualTo(4);
        assertThat(i.get("corFerragem").asString()).isEqualTo("PRETO");
        assertThat(i.get("modelo").isNull()).isTrue();
    }
}
