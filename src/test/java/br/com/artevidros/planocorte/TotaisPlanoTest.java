package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-17 (T010): totais de perfil em metros, barras e folgas por linha usada; arredondamento HALF_UP. FR-002, FR-006 e CA-1. */
class TotaisPlanoTest extends PlanoCorteTesteBase {

    @Test
    void totaisDoCasoDeReferencia() throws Exception {
        JsonNode p = plano(aprovadoReferencia());
        assertThat(p.get("totalPerfilMetros").asString()).isEqualTo("19.92");
        assertThat(p.get("totalBarras").asInt()).isEqualTo(5);
    }

    @Test
    void cadaLinhaMostraAsSuasFolgas() throws Exception {
        long id = aprovado(itemV1(), itemEsquadria(vidroId, "150.0", "100.0", 1, janela4, gold, corBranco));
        JsonNode linhas = plano(id).get("linhasUsadas");
        assertThat(linhas).hasSize(2);
        assertThat(linhas.get(0).get("linha").asString()).isEqualTo("Suprema 25");
        assertThat(linhas.get(0).get("trespasseCm").asString()).isEqualTo("3.0");
        assertThat(linhas.get(1).get("linha").asString()).isEqualTo("Gold 30");
        assertThat(linhas.get(1).get("trespasseCm").asString()).isEqualTo("3.5");
        assertThat(linhas.get(1).get("descontoAlturaCm").asString()).isEqualTo("4.5");
    }

    @Test
    void metrosArredondamHalfUpEmDuasCasas() throws Exception {
        long id = aprovadoReferencia();
        long item = itensDe(id).get(0);
        jdbc.update("UPDATE orcamento_item_cortes SET ativo = false WHERE item_id = ? AND perfil NOT LIKE 'Travessa%'", item);
        jdbc.update("UPDATE orcamento_item_cortes SET quantidade = 1, medida_cm = 1.5 WHERE item_id = ? AND ativo", item);
        JsonNode p = plano(id);
        assertThat(p.get("grupos")).hasSize(1);
        assertThat(p.get("grupos").get(0).get("totalMetros").asString()).isEqualTo("0.02");
        assertThat(p.get("totalPerfilMetros").asString()).isEqualTo("0.02");
        jdbc.update("UPDATE orcamento_item_cortes SET medida_cm = 1.4 WHERE item_id = ? AND ativo", item);
        assertThat(plano(id).get("totalPerfilMetros").asString()).isEqualTo("0.01");
    }
}
