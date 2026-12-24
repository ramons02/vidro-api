package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-18 (T005): marcar e desmarcar etapa, de forma idempotente, com contadores. FR-003 e CA-2. */
class MarcarEtapaTest extends GuiaObraTesteBase {

    @Test
    void marcarGravaAConclusaoEOsContadores() throws Exception {
        long id = comEsquadria();
        guia(id);
        long etapa = etapasIds(id).get(0);
        var r = marcarBruto(id, etapa, true);
        assertThat(status(r)).isEqualTo(200);
        JsonNode d = corpo(r).get("dados");
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Etapa atualizada.");
        assertThat(d.get("etapa").get("concluida").asBoolean()).isTrue();
        assertThat(d.get("etapa").get("concluidaEm").isNull()).isFalse();
        assertThat(d.get("concluidas").asInt()).isEqualTo(1);
        assertThat(d.get("total").asInt()).isEqualTo(7);
        assertThat(d.get("podeAssinar").asBoolean()).isFalse();
        assertThat(jdbc.queryForObject("SELECT concluida_em FROM guia_etapas WHERE id = ?", OffsetDateTime.class, etapa))
                .isNotNull();
    }

    @Test
    void marcarDuasVezesMantemOEstado() throws Exception {
        long id = comEsquadria();
        guia(id);
        long etapa = etapasIds(id).get(0);
        marcarBruto(id, etapa, true);
        OffsetDateTime primeira = jdbc.queryForObject("SELECT concluida_em FROM guia_etapas WHERE id = ?", OffsetDateTime.class, etapa);
        assertThat(status(marcarBruto(id, etapa, true))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT concluida_em FROM guia_etapas WHERE id = ?", OffsetDateTime.class, etapa))
                .isEqualTo(primeira);
        assertThat(lista(guia(id), "CLIENTE").get("concluidas").asInt() + lista(guia(id), "INSTALADOR").get("concluidas").asInt())
                .isEqualTo(1);
    }

    @Test
    void desmarcarVoltaAPendenteEZeraAData() throws Exception {
        long id = comEsquadria();
        guia(id);
        long etapa = etapasIds(id).get(0);
        marcarBruto(id, etapa, true);
        assertThat(status(marcarBruto(id, etapa, false))).isEqualTo(200);
        assertThat(status(marcarBruto(id, etapa, false))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT concluida FROM guia_etapas WHERE id = ?", Boolean.class, etapa)).isFalse();
        assertThat(jdbc.queryForObject("SELECT concluida_em IS NULL FROM guia_etapas WHERE id = ?", Boolean.class, etapa)).isTrue();
        assertThat(lista(guia(id), "INSTALADOR").get("concluidas").asInt()).isZero();
    }

    @Test
    void contadorMostraTresDeSete() throws Exception {
        long id = comEsquadria();
        JsonNode g = guia(id);
        for (int i = 0; i < 3; i++) {
            marcarBruto(id, lista(g, "INSTALADOR").get("etapas").get(i).get("id").asLong(), true);
        }
        JsonNode l = lista(guia(id), "INSTALADOR");
        assertThat(l.get("concluidas").asInt()).isEqualTo(3);
        assertThat(l.get("total").asInt()).isEqualTo(7);
    }

    @Test
    void etapaDeOutroOrcamentoRecebe404() throws Exception {
        long a = comEsquadria();
        long b = aprovadoReferencia();
        guia(a);
        guia(b);
        long etapaDeB = etapasIds(b).get(0);
        assertThat(status(marcarBruto(a, etapaDeB, true))).isEqualTo(404);
        assertThat(corpo(marcarBruto(a, etapaDeB, true)).get("mensagem").asString()).isEqualTo("Etapa não encontrada.");
        assertThat(status(marcarBruto(a, 987654L, true))).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT concluida FROM guia_etapas WHERE id = ?", Boolean.class, etapaDeB)).isFalse();
    }

    @Test
    void corpoSemValorRecebe400() throws Exception {
        long id = comEsquadria();
        guia(id);
        var r = chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                "/api/guia-obra/" + id + "/etapas/" + etapasIds(id).get(0)), "{}");
        assertThat(status(r)).isEqualTo(400);
    }
}
