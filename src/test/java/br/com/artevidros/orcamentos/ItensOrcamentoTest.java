package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T012): adicionar e remover itens, ao menos um item ativo. FR-003, CA-3, D8. */
class ItensOrcamentoTest extends OrcamentoTesteBase {

    @Test
    void semItemERecusado() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", null));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O orçamento precisa de ao menos um item.");
    }

    @Test
    void itemRemovidoFicaInativoENaoEntraNosTotais() throws Exception {
        JsonNode o = criar(corpoOrcamento(clienteId, "Box", null, umItem(), item(vidroId, "100.0", "100.0", 3)));
        long id = o.get("id").asLong();
        long primeiro = o.get("itens").get(0).get("id").asLong();
        long segundo = o.get("itens").get(1).get("id").asLong();
        String manter = "{\"id\":" + segundo + ",\"tipo\":\"VIDRO\",\"materialId\":" + vidroId
                + ",\"larguraCm\":\"100.0\",\"alturaCm\":\"100.0\",\"quantidade\":3}";
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box", null, manter), 1));
        assertThat(status(r)).isEqualTo(200);
        JsonNode salvo = corpo(r).get("dados");
        assertThat(salvo.get("itens")).hasSize(1);
        assertThat(salvo.get("itens").get(0).get("id").asLong()).isEqualTo(segundo);
        assertThat(salvo.get("valorItens").asString()).isEqualTo("1140.00");
        assertThat(jdbc.queryForObject("SELECT ativo FROM orcamento_itens WHERE id = ?", Boolean.class, primeiro)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_itens WHERE orcamento_id = ?", Integer.class, id))
                .isEqualTo(2);
    }

    @Test
    void naoPodeRemoverOUltimoItem() throws Exception {
        long id = criarPadrao().get("id").asLong();
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box", null), 1));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O orçamento precisa de ao menos um item.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_itens WHERE ativo", Integer.class)).isEqualTo(1);
    }

    @Test
    void itemNovoSemIdEAdicionadoEAsPosicoesSaoRenumeradas() throws Exception {
        JsonNode o = criarPadrao();
        long id = o.get("id").asLong();
        long primeiro = o.get("itens").get(0).get("id").asLong();
        String antigo = "{\"id\":" + primeiro + ",\"tipo\":\"VIDRO\",\"materialId\":" + vidroId
                + ",\"larguraCm\":\"120.0\",\"alturaCm\":\"190.0\",\"quantidade\":1}";
        MvcResult r = chamarJson(put("/api/orcamentos/" + id),
                comVersao(corpoOrcamento(clienteId, "Box", null, antigo, item(vidroId, "50.0", "50.0", 2)), 1));
        assertThat(status(r)).isEqualTo(200);
        JsonNode itens = corpo(r).get("dados").get("itens");
        assertThat(itens).hasSize(2);
        assertThat(itens.get(0).get("id").asLong()).isEqualTo(primeiro);
        assertThat(itens.get(0).get("posicao").asInt()).isEqualTo(1);
        assertThat(itens.get(1).get("posicao").asInt()).isEqualTo(2);
        assertThat(corpo(r).get("dados").get("valorItens").asString()).isEqualTo("1056.40");
    }

    @Test
    void itemDeOutroOrcamentoNaoEAceito() throws Exception {
        long outroItem = criarPadrao().get("itens").get(0).get("id").asLong();
        JsonNode o = criarPadrao();
        String alheio = "{\"id\":" + outroItem + ",\"tipo\":\"VIDRO\",\"materialId\":" + vidroId
                + ",\"larguraCm\":\"10.0\",\"alturaCm\":\"10.0\",\"quantidade\":1}";
        MvcResult r = chamarJson(put("/api/orcamentos/" + o.get("id").asLong()),
                comVersao(corpoOrcamento(clienteId, "Box", null, alheio), 1));
        assertThat(status(r)).isEqualTo(422);
    }
}
