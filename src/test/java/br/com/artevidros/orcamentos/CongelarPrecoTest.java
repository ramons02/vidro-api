package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.orcamentos.IOrcamentoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T017): congelamento de preço no envio. FR-011, SC-005, D4. */
class CongelarPrecoTest extends OrcamentoTesteBase {
    @Autowired
    IOrcamentoService service;

    private void mudarPreco(String novo) throws Exception {
        String c = "{\"nome\":\"Temperado incolor 8mm\",\"categoria\":\"VIDRO\",\"unidade\":\"M2\",\"preco\":\"" + novo + "\"}";
        assertThat(status(chamarJson(put("/api/materiais/" + vidroId), c))).isEqualTo(200);
    }

    @Test
    void rascunhoRecalculaComOPrecoVigenteAoSalvar() throws Exception {
        long id = criarPadrao().get("id").asLong();
        mudarPreco("450.00");
        // sem salvar, o orçamento guarda o valor da gravação anterior
        assertThat(corpo(chamar(get("/api/orcamentos/" + id))).get("dados").get("valorItens").asString()).isEqualTo("866.40");
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoPadrao(), 1));
        assertThat(status(r)).isEqualTo(200);
        JsonNode i = corpo(r).get("dados").get("itens").get(0);
        assertThat(i.get("vidroPrecoM2").asString()).isEqualTo("450.00");
        assertThat(i.get("valorItem").asString()).isEqualTo("1026.00");
    }

    @Test
    void depoisDeCongeladoNenhumPrecoENenhumPutMudaOOrcamento() throws Exception {
        long id = criarPadrao().get("id").asLong();
        service.congelar(id);
        assertThat(jdbc.queryForObject("SELECT congelado_em IS NOT NULL FROM orcamentos WHERE id = ?", Boolean.class, id)).isTrue();
        mudarPreco("999.00");
        JsonNode o = corpo(chamar(get("/api/orcamentos/" + id))).get("dados");
        assertThat(o.get("valorTotal").asString()).isEqualTo("996.36");
        assertThat(o.get("itens").get(0).get("vidroPrecoM2").asString()).isEqualTo("380.00");
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoPadrao(), 1));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento enviado não pode ser alterado.");
        assertThat(jdbc.queryForObject("SELECT valor_total FROM orcamentos WHERE id = ?", java.math.BigDecimal.class, id))
                .isEqualByComparingTo("996.36");
    }

    @Test
    void foraDeRascunhoOPutERecusado() throws Exception {
        long id = criarPadrao().get("id").asLong();
        jdbc.update("UPDATE orcamentos SET status = 'ENVIADO', congelado_em = now(), enviado_em = now(), valido_ate = current_date + 15 WHERE id = ?", id);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoPadrao(), 1));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento enviado não pode ser alterado.");
    }

    @Test
    void congelarDuasVezesNaoMudaOInstante() throws Exception {
        long id = criarPadrao().get("id").asLong();
        service.congelar(id);
        var primeiro = jdbc.queryForObject("SELECT congelado_em FROM orcamentos WHERE id = ?", java.sql.Timestamp.class, id);
        service.congelar(id);
        assertThat(jdbc.queryForObject("SELECT congelado_em FROM orcamentos WHERE id = ?", java.sql.Timestamp.class, id))
                .isEqualTo(primeiro);
    }
}
