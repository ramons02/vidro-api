package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-18 (T004): orçamento só com vidro usa o modelo de quatro etapas, escolhido na criação. FR-004 e CA-4. */
class ModeloVidroTest extends GuiaObraTesteBase {

    @Test
    void soVidroTemQuatroEtapasDoInstaladorEMesmasCincoDoCliente() throws Exception {
        long id = soVidro();
        JsonNode g = guia(id);
        assertThat(g.get("tipoGuia").asString()).isEqualTo("VIDRO");
        assertThat(descricoes(lista(g, "INSTALADOR"))).isEqualTo(INSTALADOR_VIDRO);
        assertThat(descricoes(lista(g, "CLIENTE"))).isEqualTo(CLIENTE);
        assertThat(etapasIds(id)).hasSize(9);
    }

    @Test
    void aEscolhaDoModeloValeNaCriacaoMesmoSeOOrcamentoMudar() throws Exception {
        long id = soVidro();
        guia(id);
        jdbc.update("UPDATE orcamento_itens SET tipo = 'ESQUADRIA' WHERE orcamento_id = ?", id);
        JsonNode g = guia(id);
        assertThat(descricoes(lista(g, "INSTALADOR"))).isEqualTo(INSTALADOR_VIDRO);
        assertThat(etapasIds(id)).hasSize(9);
    }

    @Test
    void orcamentoMistoUsaOModeloDeEsquadria() throws Exception {
        long id = aprovado(umItem(), itemV1());
        assertThat(descricoes(lista(guia(id), "INSTALADOR"))).isEqualTo(INSTALADOR_ESQUADRIA);
    }
}
