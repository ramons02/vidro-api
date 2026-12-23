package br.com.artevidros.orcamentos.esquadria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.orcamentos.IOrcamentoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;

/** HU-12 (T014): depois de congelado, linha e tipologia não alteram o orçamento. FR-010, SC-004. */
class CongelarEsquadriaTest extends EsquadriaTesteBase {
    @Autowired
    IOrcamentoService service;

    @Test
    void mudarPrecoTrespasseEDescontoDaLinhaNaoAlteraOOrcamentoCongelado() throws Exception {
        long id = criar(corpoV1()).get("id").asLong();
        service.congelar(id);
        jdbc.update("UPDATE linhas_aluminio SET preco_metro = 99, trespasse_cm = 9, desconto_altura_cm = 9, nome = 'Outra' WHERE id = ?", suprema);
        jdbc.update("UPDATE tipologias SET folhas = 2, meia_esquadria = false WHERE id = ?", janela4);
        try {
            JsonNode o = corpo(chamar(get("/api/orcamentos/" + id))).get("dados");
            JsonNode e = o.get("itens").get(0).get("esquadria");
            assertThat(o.get("valorTotal").asString()).isEqualTo("1919.30");
            assertThat(e.get("valorPerfil").asString()).isEqualTo("756.96");
            assertThat(e.get("linhaNome").asString()).isEqualTo("Suprema 25");
            assertThat(e.get("precoMetro").asString()).isEqualTo("38.00");
            assertThat(e.get("numFolhas").asInt()).isEqualTo(4);
            assertThat(e.get("cortes").get(2).get("medidaCm").asString()).isEqualTo("53.0");
            assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoV1(), 1)))).isEqualTo(409);
        } finally {
            jdbc.update("UPDATE tipologias SET folhas = 4, meia_esquadria = true WHERE id = ?", janela4);
        }
    }

    @Test
    void rascunhoRecalculaComALinhaVigenteAoSalvar() throws Exception {
        long id = criar(corpoV1()).get("id").asLong();
        jdbc.update("UPDATE linhas_aluminio SET preco_metro = 64.00, trespasse_cm = 4.0, desconto_altura_cm = 5.0 WHERE id = ?", suprema);
        JsonNode o = corpo(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoV1(), 1))).get("dados");
        assertThat(o.get("itens").get(0).get("valorItem").asString()).isEqualTo("2186.88");
    }
}
