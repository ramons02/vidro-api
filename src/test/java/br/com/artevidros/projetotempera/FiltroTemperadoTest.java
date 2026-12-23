package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-16 (T011): só vidro temperado entra; os demais são contados. FR-007 e CA-1. */
class FiltroTemperadoTest extends TemperaTesteBase {

    @Test
    void vidroComumFicaForaEEContado() throws Exception {
        long id = aprovado(itemAvulso(), itemComum(), itemComum());
        JsonNode p = projeto(id);
        assertThat(p.get("grupos").get(0).get("pecas")).hasSize(1);
        assertThat(p.get("itensForaDaTempera").asInt()).isEqualTo(2);
    }

    @Test
    void semNenhumTemperadoAListaFicaVaziaENaoPodeEnviar() throws Exception {
        long id = aprovado(itemComum());
        JsonNode p = projeto(id);
        assertThat(p.get("grupos")).isEmpty();
        assertThat(p.get("podeEnviar").asBoolean()).isFalse();
        assertThat(p.get("areaTotalM2").asString()).isEqualTo("0.00");
        assertThat(p.get("itensForaDaTempera").asInt()).isEqualTo(1);
    }

    @Test
    void esquadriaComVidroComumTambemFicaFora() throws Exception {
        long id = aprovado(itemEsquadria(comumId, "200.0", "120.0", 1, janela4, suprema, corBranco));
        JsonNode p = projeto(id);
        assertThat(p.get("grupos")).isEmpty();
        assertThat(p.get("itensForaDaTempera").asInt()).isEqualTo(1);
    }
}
