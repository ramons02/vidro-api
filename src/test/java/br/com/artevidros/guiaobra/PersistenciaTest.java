package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-18 (T010): o progresso fica salvo no orçamento entre chamadas. FR-012 e SC-002. */
class PersistenciaTest extends GuiaObraTesteBase {

    @Test
    void marcasSobrevivemAReaberturaDaGuia() throws Exception {
        long id = comEsquadria();
        JsonNode g = guia(id);
        long a = lista(g, "INSTALADOR").get("etapas").get(0).get("id").asLong();
        long b = lista(g, "CLIENTE").get("etapas").get(2).get("id").asLong();
        marcarBruto(id, a, true);
        marcarBruto(id, b, true);
        JsonNode depois = guia(id);
        assertThat(lista(depois, "INSTALADOR").get("etapas").get(0).get("concluida").asBoolean()).isTrue();
        assertThat(lista(depois, "INSTALADOR").get("etapas").get(1).get("concluida").asBoolean()).isFalse();
        assertThat(lista(depois, "CLIENTE").get("etapas").get(2).get("concluida").asBoolean()).isTrue();
        assertThat(lista(depois, "INSTALADOR").get("concluidas").asInt()).isEqualTo(1);
        assertThat(lista(depois, "CLIENTE").get("concluidas").asInt()).isEqualTo(1);
    }

    @Test
    void etapasSaemNaOrdemDoModelo() throws Exception {
        long id = comEsquadria();
        JsonNode l = lista(guia(id), "INSTALADOR");
        for (int i = 0; i < 7; i++) {
            assertThat(l.get("etapas").get(i).get("ordem").asInt()).isEqualTo(i + 1);
        }
    }
}
