package br.com.artevidros.orcamentos.esquadria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.JsonNode;

/** HU-12 (T017): o servidor ignora cortes e valores do cliente e não registra medidas em log. FR-015. */
@ExtendWith(OutputCaptureExtension.class)
class RecalculoEsquadriaTest extends EsquadriaTesteBase {

    @Test
    void ignoraCortesEValoresEnviadosPeloCliente() throws Exception {
        String falso = "{\"tipo\":\"ESQUADRIA\",\"materialId\":" + vidroId + ",\"larguraCm\":\"200.0\",\"alturaCm\":\"120.0\","
                + "\"quantidade\":1,\"valorItem\":\"0.01\",\"valorVidro\":\"0.01\",\"esquadria\":{\"tipologiaId\":" + janela4
                + ",\"linhaId\":" + suprema + ",\"corId\":" + corBranco + ",\"valorPerfil\":\"0.01\",\"perfilTotalM\":\"0.001\","
                + "\"precoMetro\":\"0.01\",\"trespasseCm\":\"99.0\",\"cortes\":[{\"peca\":\"X\",\"quantidade\":1,\"medidaCm\":\"1.0\",\"anguloGraus\":45}]}}";
        JsonNode i = criar(corpoOrcamento(clienteId, "Janela", null, falso)).get("itens").get(0);
        assertThat(i.get("valorItem").asString()).isEqualTo("1668.96");
        assertThat(i.get("esquadria").get("valorPerfil").asString()).isEqualTo("756.96");
        assertThat(i.get("esquadria").get("precoMetro").asString()).isEqualTo("38.00");
        assertThat(i.get("esquadria").get("cortes")).hasSize(4);
        assertThat(i.get("esquadria").get("cortes").get(0).get("peca").asString()).isEqualTo("Marco superior/inferior");
    }

    @Test
    void nenhumaMedidaNemValorApareceNosRegistros(CapturedOutput saida) throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Janela Secretissima", null, itemEsquadria(vidroId, "217.7", "133.3", 1, janela4, suprema, corBranco))).get("id").asLong();
        criarBruto(corpoOrcamento(clienteId, "x", null, itemEsquadria(vidroId, "217.7", "3.1", 1, janela4, suprema, corBranco)));
        chamar(get("/api/orcamentos/" + id));
        assertThat(saida.getAll()).doesNotContain("217.7", "133.3", "Secretissima", "Maria Teste");
    }
}
