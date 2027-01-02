package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-36 (T007, T015 e T019): produto, modelo, folhas e cor no item de vidro. FR-003, FR-005, FR-009. */
class ProdutoNoItemTest extends OrcamentoTesteBase {

    private String comProduto(String produto, String modelo, String folhas, String cor) {
        String extra = (produto == null ? "" : ",\"produto\":\"" + produto + "\"")
                + (modelo == null ? "" : ",\"modeloPeca\":\"" + modelo + "\"")
                + (folhas == null ? "" : ",\"folhas\":" + folhas)
                + (cor == null ? "" : ",\"corFerragem\":\"" + cor + "\"");
        return umItem().replace("}", extra + "}");
    }

    private String janela() {
        return comProduto("JANELA", "janela-correr", "4", "PRETO");
    }

    private String corpoDe(String item) {
        return corpoOrcamento(clienteId, "Janela da sala", null, item);
    }

    private static String comId(String item, long id) {
        return item.replaceFirst("\\{", "{\"id\":" + id + ",");
    }

    private JsonNode salvar(JsonNode orcamento, String item) throws Exception {
        String corpo = comVersao(corpoDe(comId(item, orcamento.get("itens").get(0).get("id").asLong())),
                orcamento.get("versao").asInt());
        MvcResult r = chamarJson(put("/api/orcamentos/" + orcamento.get("id").asLong()), corpo);
        assertThat(status(r)).isEqualTo(200);
        return corpo(r).get("dados");
    }

    private static void assertJanela(JsonNode item) {
        assertThat(item.get("produto").asString()).isEqualTo("JANELA");
        assertThat(item.get("modeloPeca").asString()).isEqualTo("janela-correr");
        assertThat(item.get("folhas").asInt()).isEqualTo(4);
        assertThat(item.get("corFerragem").asString()).isEqualTo("PRETO");
    }

    private static void assertSemProduto(JsonNode item) {
        for (String campo : new String[] { "produto", "modeloPeca", "folhas", "corFerragem" }) {
            assertThat(item.get(campo).isNull()).as(campo).isTrue();
        }
    }

    @Test
    void gravaEDevolveAsEscolhas() throws Exception {
        assertJanela(criar(corpoDe(janela())).get("itens").get(0));
    }

    @Test
    void valorIgualComESemProduto() throws Exception {
        JsonNode sem = criar(corpoDe(umItem()));
        JsonNode com = criar(corpoDe(janela()));
        for (String campo : new String[] { "areaTotalM2", "valorItens", "valorInstalacao", "valorTotal" }) {
            assertThat(com.get(campo).asString()).as(campo).isEqualTo(sem.get(campo).asString());
        }
        assertThat(com.get("itens").get(0).get("valorItem").asString())
                .isEqualTo(sem.get("itens").get(0).get("valorItem").asString());
    }

    @Test
    void corAusenteValeCromado() throws Exception {
        JsonNode item = criar(corpoDe(comProduto("PORTA", "porta-abrir", "1", null))).get("itens").get(0);
        assertThat(item.get("corFerragem").asString()).isEqualTo("CROMADO");
    }

    @Test
    void itemSemProdutoContinuaAceito() throws Exception {
        assertSemProduto(criar(corpoDe(umItem())).get("itens").get(0));
    }

    @Test
    void salvarSemOsCamposMantemOGravado() throws Exception {
        assertJanela(salvar(criar(corpoDe(janela())), umItem()).get("itens").get(0));
    }

    @Test
    void itemAntigoPodeReceberProduto() throws Exception {
        assertJanela(salvar(criar(corpoDe(umItem())), janela()).get("itens").get(0));
    }

    @Test
    void recusaCombinacoesInvalidas() throws Exception {
        recusa(comProduto(null, "janela-correr", "4", null), "produto", "Escolha o produto.");
        recusa(comProduto("PORTAO", "janela-correr", "4", null), "produto", "Escolha o produto.");
        recusa(comProduto("PORTA", "janela-correr", "4", null), "modeloPeca", "Modelo inválido para o produto.");
        recusa(comProduto("JANELA", null, "4", null), "modeloPeca", "Modelo inválido para o produto.");
        recusa(comProduto("JANELA", "janela-correr", "5", null), "folhas", "Quantidade de folhas inválida para o modelo.");
        recusa(comProduto("JANELA", "janela-correr", null, null), "folhas", "Quantidade de folhas inválida para o modelo.");
        recusa(comProduto("JANELA", "janela-correr", "4", "ROSA"), "corFerragem", "Cor de ferragem inválida.");
    }

    private void recusa(String item, String campo, String mensagem) throws Exception {
        MvcResult r = criarBruto(corpoDe(item));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
        assertThat(corpo(r).toString()).contains("itens[0]." + campo);
    }
}
