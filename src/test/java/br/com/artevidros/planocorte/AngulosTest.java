package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-17 (T011): ângulos por peça, lidos da lista de corte da HU-12. FR-005 e CA-4. */
class AngulosTest extends PlanoCorteTesteBase {

    private void conferir(JsonNode grupo, String esperado) {
        for (JsonNode b : grupo.get("barras")) {
            for (JsonNode peca : b.get("pecas")) {
                assertThat(peca.get("angulo").asString()).isEqualTo(esperado);
            }
        }
    }

    @Test
    void marcoComMeiaEsquadriaTem45GrausEFolhasTem90() throws Exception {
        long propria = inserirPropriaAluminio("Janela própria 2 folhas", 2, suprema, "3.0", "4.0", true);
        JsonNode p = plano(aprovado(itemEsquadria(vidroId, "200.0", "120.0", 1, propria, suprema, corBranco)));
        conferir(grupo(p, "Marco Suprema 25", "Branco"), "45° / 45°");
        conferir(grupo(p, "Travessa Suprema 25", "Branco"), "90° / 90°");
        conferir(grupo(p, "Montante Suprema 25", "Branco"), "90° / 90°");
    }

    @Test
    void marcoSemMeiaEsquadriaTem90Graus() throws Exception {
        long propria = inserirPropriaAluminio("Janela reta 2 folhas", 2, suprema, "3.0", "4.0", false);
        JsonNode p = plano(aprovado(itemEsquadria(vidroId, "200.0", "120.0", 1, propria, suprema, corBranco)));
        conferir(grupo(p, "Marco Suprema 25", "Branco"), "90° / 90°");
    }

    @Test
    void anguloDaApiIgualAoDaListaDeCorte() throws Exception {
        long id = aprovadoReferencia();
        int graus = jdbc.queryForObject("SELECT angulo_graus FROM orcamento_item_cortes WHERE item_id = ? AND perfil LIKE 'Marco%'"
                + " LIMIT 1", Integer.class, itensDe(id).get(0));
        conferir(grupo(plano(id), "Marco Suprema 25", "Branco"), graus + "° / " + graus + "°");
    }
}
