package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T010): criação do rascunho. FR-001, FR-010, CA-1. */
class CriarOrcamentoTest extends OrcamentoTesteBase {

    @Test
    void criaRascunhoComUmItemEOsTotais() throws Exception {
        MvcResult r = criarBruto(corpoPadrao());
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento criado.");
        JsonNode o = corpo(r).get("dados");
        assertThat(o.get("status").asString()).isEqualTo("RASCUNHO");
        assertThat(o.get("versao").asInt()).isEqualTo(1);
        assertThat(o.get("numero").asInt()).isEqualTo(1);
        assertThat(o.get("numeroFormatado").asString()).isEqualTo("#0001");
        assertThat(o.get("clienteId").asLong()).isEqualTo(clienteId);
        assertThat(o.get("clienteNome").asString()).isEqualTo("Maria Teste");
        assertThat(o.get("descricao").asString()).isEqualTo("Box de banheiro");
        assertThat(o.get("areaTotalM2").asString()).isEqualTo("2.2800");
        assertThat(o.get("valorItens").asString()).isEqualTo("866.40");
        assertThat(o.get("valorInstalacao").asString()).isEqualTo("129.96");
        assertThat(o.get("valorTotal").asString()).isEqualTo("996.36");
        assertThat(o.get("itens")).hasSize(1);
        JsonNode i = o.get("itens").get(0);
        assertThat(i.get("posicao").asInt()).isEqualTo(1);
        assertThat(i.get("tipo").asString()).isEqualTo("VIDRO");
        assertThat(i.get("vidroNome").asString()).isEqualTo("Temperado incolor 8mm");
        assertThat(i.get("vidroPrecoM2").asString()).isEqualTo("380.00");
        assertThat(i.get("larguraCm").asString()).isEqualTo("120.0");
        assertThat(i.get("areaM2").asString()).isEqualTo("2.2800");
        assertThat(i.get("valorItem").asString()).isEqualTo("866.40");
    }

    @Test
    void somaVariosItens() throws Exception {
        JsonNode o = criar(corpoOrcamento(clienteId, "Janelas", null, umItem(), item(vidroId, "100.0", "100.0", 3)));
        assertThat(o.get("itens")).hasSize(2);
        assertThat(o.get("valorItens").asString()).isEqualTo("2006.40");
        assertThat(o.get("areaTotalM2").asString()).isEqualTo("5.2800");
        assertThat(o.get("itens").get(1).get("posicao").asInt()).isEqualTo(2);
    }

    @Test
    void semClienteRecebe422() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(null, "Box", null, umItem()));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Escolha o cliente.");
    }

    @Test
    void clienteInexistenteRecebe422() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(999999L, "Box", null, umItem()));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Escolha o cliente.");
    }

    @Test
    void semDescricaoRecebe400() throws Exception {
        for (String d : new String[] {null, "", "   "}) {
            MvcResult r = criarBruto(corpoOrcamento(clienteId, d, null, umItem()));
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe a descrição da obra.");
            assertThat(corpo(r).get("erros").get(0).get("campo").asString()).isEqualTo("descricao");
        }
    }

    @Test
    void descricaoComMaisDe200CaracteresRecebe400() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "a".repeat(201), null, umItem()));
        assertThat(status(r)).isEqualTo(400);
    }

    @Test
    void buscaPorIdEDevolve404SeNaoExiste() throws Exception {
        long id = criarPadrao().get("id").asLong();
        MvcResult r = chamar(get("/api/orcamentos/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("id").asLong()).isEqualTo(id);
        MvcResult nao = chamar(get("/api/orcamentos/999999"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void identificadorLocalInvalidoRecebe400() throws Exception {
        MvcResult r = criarBruto(corpoPadrao().replaceFirst("\"idLocal\":\"[^\"]+\"", "\"idLocal\":\"x\""));
        assertThat(status(r)).isEqualTo(400);
    }
}
