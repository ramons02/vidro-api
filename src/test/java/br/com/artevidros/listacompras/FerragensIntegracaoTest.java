package br.com.artevidros.listacompras;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-26 (T008): o orçamento atual não guarda ferragens nem acessórios, então eles não aparecem. FR-004. */
class FerragensIntegracaoTest extends ListaComprasTesteBase {

    @Test
    void semItensDeFerragemNaoHaLinhasDeFerragem() throws Exception {
        long roldana = cadastrarMaterial("Roldana dupla", "FERRAGEM", "UN", "12.50");
        long id = aprovadoPadrao();
        JsonNode lista = lista(id);
        assertThat(linha(lista, "Roldana dupla")).isNull();
        assertThat(roldana).isPositive();
    }
}
