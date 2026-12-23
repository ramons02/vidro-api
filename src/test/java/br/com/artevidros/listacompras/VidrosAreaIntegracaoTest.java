package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-26 (T007): m² do projeto para têmpera, só dos vidros temperados. FR-003 e CA-3. */
class VidrosAreaIntegracaoTest extends ListaComprasTesteBase {

    @Test
    void areaVemDoProjetoParaTemperaArredondadaParaCima() throws Exception {
        long id = aprovadoPadrao();
        JsonNode projeto = projeto(id);
        assertThat(projeto.get("areaTotalM2").asString()).isEqualTo("3.65");
        JsonNode l = linha(lista(id), "Temperado incolor 8mm");
        // esquadria 4 x (47,0 x 109,0) = 2,0492 m2 e avulso 2 x (100,0 x 80,0) = 1,6 m2: 3,6492 -> 3,65
        assertThat(l.get("necessario").decimalValue()).isEqualByComparingTo("3.65");
        assertThat(l.get("unidade").asString()).isEqualTo("m²");
        assertThat(l.get("precoUnitario").decimalValue()).isEqualByComparingTo("380.00");
        assertThat(l.get("subtotal").decimalValue()).isEqualByComparingTo("1387.00");
        assertThat(grupo(lista(id), "Vidraçaria Exemplo").get("total").decimalValue()).isEqualByComparingTo("1387.00");
    }
}
