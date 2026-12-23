package br.com.artevidros.orcamentos.esquadria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-12 (T013): gravação do snapshot e dos cortes. FR-005, FR-006, FR-010, CA-4, CA-5. */
class GravarEsquadriaTest extends EsquadriaTesteBase {

    @Test
    void gravaSnapshotECortesEConferemComV1() throws Exception {
        JsonNode o = criar(corpoV1());
        long item = o.get("itens").get(0).get("id").asLong();
        var e = jdbc.queryForMap("SELECT * FROM orcamento_itens_esquadria WHERE item_id = ?", item);
        assertThat(e.get("tipologia_nome")).isEqualTo("Janela 4 folhas");
        assertThat(e.get("linha_nome")).isEqualTo("Suprema 25");
        assertThat(e.get("cor_nome")).isEqualTo("Branco");
        assertThat(((Number) e.get("num_folhas")).intValue()).isEqualTo(4);
        assertThat(e.get("marco_meia_esquadria")).isEqualTo(true);
        assertThat((BigDecimal) e.get("preco_metro")).isEqualByComparingTo("38.00");
        assertThat((BigDecimal) e.get("perfil_total_m")).isEqualByComparingTo("19.920");
        assertThat((BigDecimal) e.get("valor_perfil")).isEqualByComparingTo("756.96");
        var cortes = jdbc.queryForList("SELECT * FROM orcamento_item_cortes WHERE item_id = ? AND ativo ORDER BY ordem", item);
        assertThat(cortes).hasSize(4);
        assertThat(((Number) cortes.get(2).get("quantidade")).intValue()).isEqualTo(8);
        assertThat((BigDecimal) cortes.get(2).get("medida_cm")).isEqualByComparingTo("53.0");
        assertThat(((Number) cortes.get(0).get("angulo_graus")).intValue()).isEqualTo(45);
        var linha = jdbc.queryForMap("SELECT valor_vidro, valor_item, area_m2 FROM orcamento_itens WHERE id = ?", item);
        assertThat((BigDecimal) linha.get("valor_vidro")).isEqualByComparingTo("912.00");
        assertThat((BigDecimal) linha.get("valor_item")).isEqualByComparingTo("1668.96");
    }

    @Test
    void recalcularTornaInativosOsCortesAntigosESubstituiPorNovos() throws Exception {
        JsonNode o = criar(corpoV1());
        long id = o.get("id").asLong();
        long item = o.get("itens").get(0).get("id").asLong();
        String novo = "{\"id\":" + item + "," + itemEsquadria(vidroId, "300.0", "120.0", 1, janela4, suprema, corBranco).substring(1);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Janela da sala", null, novo), 1));
        assertThat(status(r)).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_item_cortes WHERE item_id = ? AND ativo", Integer.class, item)).isEqualTo(4);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_item_cortes WHERE item_id = ? AND NOT ativo", Integer.class, item)).isEqualTo(4);
        JsonNode cortes = corpo(r).get("dados").get("itens").get(0).get("esquadria").get("cortes");
        assertThat(cortes).hasSize(4);
        assertThat(cortes.get(0).get("medidaCm").asString()).isEqualTo("300.0");
        assertThat(cortes.get(2).get("medidaCm").asString()).isEqualTo("78.0");
    }

    @Test
    void itemQueVoltaParaVidroDescartaAEsquadria() throws Exception {
        JsonNode o = criar(corpoV1());
        long id = o.get("id").asLong();
        long item = o.get("itens").get(0).get("id").asLong();
        String vidro = "{\"id\":" + item + "," + umItem().substring(1);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Janela da sala", null, vidro), 1));
        assertThat(status(r)).isEqualTo(200);
        JsonNode i = corpo(r).get("dados").get("itens").get(0);
        assertThat(i.get("tipo").asString()).isEqualTo("VIDRO");
        assertThat(i.get("esquadria").isNull()).isTrue();
        assertThat(i.get("valorItem").asString()).isEqualTo("866.40");
        assertThat(jdbc.queryForObject("SELECT ativo FROM orcamento_itens_esquadria WHERE item_id = ?", Boolean.class, item)).isFalse();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_item_cortes WHERE item_id = ? AND ativo", Integer.class, item)).isZero();
    }

    @Test
    void itemQueViraEsquadriaDepoisDeVidroGravaOBloco() throws Exception {
        JsonNode o = criarPadrao();
        long id = o.get("id").asLong();
        long item = o.get("itens").get(0).get("id").asLong();
        String esq = "{\"id\":" + item + "," + itemV1().substring(1);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box de banheiro", null, esq), 1));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("itens").get(0).get("valorItem").asString()).isEqualTo("1668.96");
        // e de volta, de novo para esquadria, reaproveita a linha do bloco
        String vidro = "{\"id\":" + item + "," + umItem().substring(1);
        chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box de banheiro", null, vidro), 2));
        MvcResult de = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box de banheiro", null, esq), 3));
        assertThat(status(de)).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamento_itens_esquadria WHERE item_id = ?", Integer.class, item)).isEqualTo(1);
        assertThat(corpo(chamar(get("/api/orcamentos/" + id))).get("dados").get("itens").get(0).get("esquadria").get("cortes")).hasSize(4);
    }
}
