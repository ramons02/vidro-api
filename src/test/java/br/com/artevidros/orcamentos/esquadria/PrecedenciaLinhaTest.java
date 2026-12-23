package br.com.artevidros.orcamentos.esquadria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-12 (T015): troca de linha e precedência entre linha e tipologia. FR-007, CA-6, D3. */
class PrecedenciaLinhaTest extends EsquadriaTesteBase {

    private JsonNode criarCom(long tipologia, long linha) throws Exception {
        return criar(corpoOrcamento(clienteId, "Janela", null, itemEsquadria(vidroId, "200.0", "120.0", 1, tipologia, linha, corBranco)));
    }

    private static String medida(JsonNode orcamento, int corte) {
        return orcamento.get("itens").get(0).get("esquadria").get("cortes").get(corte).get("medidaCm").asString();
    }

    @Test
    void trocarALinhaTrazOsParametrosDaNovaLinha() throws Exception {
        JsonNode o = criarCom(janela4, suprema);
        assertThat(o.get("itens").get(0).get("valorItem").asString()).isEqualTo("1668.96");
        long id = o.get("id").asLong();
        long item = o.get("itens").get(0).get("id").asLong();
        String trocado = "{\"id\":" + item + "," + itemEsquadria(vidroId, "200.0", "120.0", 1, janela4, pesada, corBranco).substring(1);
        JsonNode novo = corpo(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Janela", null, trocado), 1))).get("dados");
        assertThat(medida(novo, 2)).isEqualTo("54.0");
        assertThat(medida(novo, 3)).isEqualTo("115.0");
        assertThat(novo.get("itens").get(0).get("esquadria").get("valorPerfil").asString()).isEqualTo("1274.88");
        assertThat(novo.get("itens").get(0).get("valorItem").asString()).isEqualTo("2186.88");
        assertThat(novo.get("itens").get(0).get("esquadria").get("linhaNome").asString()).isEqualTo("Linha 32 Pesada");
    }

    @Test
    void tipologiaPropriaValeSoNaPropriaLinha() throws Exception {
        long propria = inserirPropriaAluminio("Janela especial", 4, suprema, "6.0", "7.0", true);
        JsonNode naLinhaDela = criarCom(propria, suprema);
        assertThat(medida(naLinhaDela, 2)).isEqualTo("56.0");
        assertThat(medida(naLinhaDela, 3)).isEqualTo("113.0");
        JsonNode emOutra = criarCom(propria, gold);
        assertThat(medida(emOutra, 2)).isEqualTo("53.5");
        assertThat(medida(emOutra, 3)).isEqualTo("115.5");
        assertThat(emOutra.get("itens").get(0).get("esquadria").get("precoMetro").asString()).isEqualTo("52.00");
    }

    @Test
    void bibliotecaUsaSempreOsValoresDaLinha() throws Exception {
        assertThat(medida(criarCom(janela4, gold), 2)).isEqualTo("53.5");
        assertThat(medida(criarCom(janela4, suprema), 2)).isEqualTo("53.0");
    }

    @Test
    void semMeiaEsquadriaOMarcoSaiEm90() throws Exception {
        long propria = inserirPropriaAluminio("Janela reta", 2, suprema, "3.0", "4.0", false);
        JsonNode o = criarCom(propria, suprema);
        JsonNode cortes = o.get("itens").get(0).get("esquadria").get("cortes");
        assertThat(cortes.get(0).get("anguloGraus").asInt()).isEqualTo(90);
        assertThat(o.get("itens").get(0).get("esquadria").get("marcoMeiaEsquadria").asBoolean()).isFalse();
    }
}
