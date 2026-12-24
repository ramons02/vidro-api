package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-26 (T012): só orçamento Aprovado gera; os demais recebem 422 e o inexistente 404. FR-009. */
class StatusOrcamentoTest extends ListaComprasTesteBase {
    private static final String MSG = "A lista de compras só pode ser gerada para orçamento aprovado.";

    @Test
    void aprovadoGeraComMensagemDeSucesso() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = listaBruta(id, "");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Lista de compras gerada.");
        assertThat(corpo(r).get("dados").get("numero").asString()).isEqualTo("0001");
        assertThat(corpo(r).get("dados").get("abaterEstoque").asBoolean()).isTrue();
    }

    @Test
    void rascunhoEnviadoERecusadoRecebem422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        assertThat(status(listaBruta(rascunho, ""))).isEqualTo(422);
        assertThat(corpo(listaBruta(rascunho, "")).get("mensagem").asString()).isEqualTo(MSG);

        long enviado = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        enviar(enviado);
        assertThat(status(listaBruta(enviado, ""))).isEqualTo(422);
        assertThat(status(excelBruto(enviado, ""))).isEqualTo(422);

        long recusado = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        enviar(recusado);
        chamar(post("/api/orcamentos/" + recusado + "/recusar"));
        assertThat(status(listaBruta(recusado, ""))).isEqualTo(422);
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        MvcResult r = listaBruta(987654L, "");
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
        assertThat(status(excelBruto(987654L, ""))).isEqualTo(404);
    }

    @Test
    void parametroAbaterEstoqueInvalidoRecebe400() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = listaBruta(id, "?abaterEstoque=talvez");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Parâmetro inválido.");
        assertThat(status(excelBruto(id, "?abaterEstoque=talvez"))).isEqualTo(400);
    }
}
