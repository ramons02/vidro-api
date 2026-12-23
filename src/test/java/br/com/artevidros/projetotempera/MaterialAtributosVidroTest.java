package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.materiais.MaterialRequest;
import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-16 (T021): espessura e temperado no cadastro de materiais. FR-007. */
class MaterialAtributosVidroTest extends AdminIntegracaoBase {

    @BeforeEach
    void limpar() {
        jdbc.update("DELETE FROM materiais");
    }

    private MvcResult cadastrar(String categoria, String unidade, String extras) throws Exception {
        return chamarJson(post("/api/materiais"), "{\"nome\":\"Material " + categoria + extras.hashCode() + "\",\"categoria\":\""
                + categoria + "\",\"unidade\":\"" + unidade + "\",\"preco\":\"100.00\"" + extras + "}");
    }

    @Test
    void vidroAceitaEspessuraETemperadoEDevolve() throws Exception {
        MvcResult r = cadastrar("VIDRO", "M2", ",\"espessuraMm\":8,\"temperado\":true");
        assertThat(status(r)).isEqualTo(201);
        JsonNode m = corpo(r).get("dados");
        assertThat(m.get("espessuraMm").asInt()).isEqualTo(8);
        assertThat(m.get("temperado").asBoolean()).isTrue();
        JsonNode lido = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/materiais/" + m.get("id").asLong()))).get("dados");
        assertThat(lido.get("espessuraMm").asInt()).isEqualTo(8);
        assertThat(lido.get("temperado").asBoolean()).isTrue();
    }

    @Test
    void semOsCamposVidroFicaNaoTemperado() throws Exception {
        JsonNode m = corpo(cadastrar("VIDRO", "M2", "")).get("dados");
        assertThat(m.get("espessuraMm").isNull()).isTrue();
        assertThat(m.get("temperado").asBoolean()).isFalse();
    }

    @Test
    void espessuraForaDe2A30Recebe400() throws Exception {
        for (String e : new String[] {"1", "31", "0", "-5"}) {
            MvcResult r = cadastrar("VIDRO", "M2", ",\"espessuraMm\":" + e);
            assertThat(status(r)).isEqualTo(400);
        }
        assertThat(status(cadastrar("VIDRO", "M2", ",\"espessuraMm\":2"))).isEqualTo(201);
        assertThat(status(cadastrar("VIDRO", "M2", ",\"espessuraMm\":30"))).isEqualTo(201);
    }

    @Test
    void outraCategoriaNaoAceitaEspessuraNemTemperado() throws Exception {
        MvcResult a = cadastrar("FERRAGEM", "UN", ",\"espessuraMm\":8");
        assertThat(status(a)).isEqualTo(400);
        assertThat(corpo(a).get("mensagem").asString()).isEqualTo("Espessura e temperado só valem para vidro.");
        assertThat(status(cadastrar("PERFIL", "BARRA", ",\"temperado\":true"))).isEqualTo(400);
        assertThat(status(cadastrar("FERRAGEM", "UN", ",\"temperado\":false"))).isEqualTo(201);
    }

    @Test
    void edicaoAlteraEspessuraETemperado() throws Exception {
        long id = corpo(cadastrar("VIDRO", "M2", "")).get("dados").get("id").asLong();
        MvcResult r = chamarJson(put("/api/materiais/" + id), "{\"nome\":\"Vidro editado\",\"categoria\":\"VIDRO\","
                + "\"unidade\":\"M2\",\"preco\":\"100.00\",\"espessuraMm\":10,\"temperado\":true}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("espessuraMm").asInt()).isEqualTo(10);
        assertThat(jdbc.queryForObject("SELECT temperado FROM materiais WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void construtorAntigoMantemCompatibilidade() {
        MaterialRequest r = new MaterialRequest("A", "VIDRO", "M2", "1.00");
        assertThat(r.espessuraMm()).isNull();
        assertThat(r.temperado()).isNull();
    }
}
