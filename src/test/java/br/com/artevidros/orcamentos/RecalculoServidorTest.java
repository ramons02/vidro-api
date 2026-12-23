package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-11 (T018): o servidor ignora valores e nomes vindos do cliente e recalcula tudo. FR-016, D3. */
class RecalculoServidorTest extends OrcamentoTesteBase {

    @Test
    void ignoraTotaisPrecoENomeEnviadosPeloCliente() throws Exception {
        String itemFalso = "{\"tipo\":\"VIDRO\",\"materialId\":" + vidroId + ",\"larguraCm\":\"120.0\",\"alturaCm\":\"190.0\","
                + "\"quantidade\":1,\"vidroPrecoM2\":\"1.00\",\"vidroNome\":\"Falso\",\"areaM2\":\"9.9999\","
                + "\"valorItem\":\"0.01\",\"valorVidro\":\"0.01\"}";
        String corpo = corpoOrcamento(clienteId, "Box", "\"valorTotal\":\"1.00\",\"valorItens\":\"1.00\","
                + "\"valorInstalacao\":\"0.00\",\"areaTotalM2\":\"0.0001\",\"numero\":999,\"status\":\"ENVIADO\"", itemFalso);
        JsonNode o = criar(corpo);
        assertThat(o.get("valorTotal").asString()).isEqualTo("996.36");
        assertThat(o.get("valorItens").asString()).isEqualTo("866.40");
        assertThat(o.get("areaTotalM2").asString()).isEqualTo("2.2800");
        assertThat(o.get("numero").asInt()).isEqualTo(1);
        assertThat(o.get("status").asString()).isEqualTo("RASCUNHO");
        JsonNode i = o.get("itens").get(0);
        assertThat(i.get("vidroNome").asString()).isEqualTo("Temperado incolor 8mm");
        assertThat(i.get("vidroPrecoM2").asString()).isEqualTo("380.00");
        assertThat(i.get("valorItem").asString()).isEqualTo("866.40");
    }

    @Test
    void usaOsVetoresDaSpecComPrecosDeMaterial() throws Exception {
        long m240 = cadastrarMaterial("Laminado 8mm", "VIDRO", "M2", "240.00");
        long m450 = cadastrarMaterial("Fume 10mm", "VIDRO", "M2", "450.00");
        JsonNode o = criar(corpoOrcamento(clienteId, "Vetores", "\"percentualInstalacao\":\"15.00\"",
                item(m450, "100.0", "100.0", 3), umItem()));
        assertThat(o.get("valorItens").asString()).isEqualTo("2216.40");
        assertThat(o.get("valorInstalacao").asString()).isEqualTo("332.46");
        assertThat(o.get("valorTotal").asString()).isEqualTo("2548.86");
        JsonNode p = criar(corpoOrcamento(clienteId, "Vetor 3", "\"percentualInstalacao\":\"10.00\"", item(m240, "33.3", "77.7", 7)));
        assertThat(p.get("itens").get(0).get("areaM2").asString()).isEqualTo("1.8112");
        assertThat(p.get("valorTotal").asString()).isEqualTo("478.16");
    }
}
