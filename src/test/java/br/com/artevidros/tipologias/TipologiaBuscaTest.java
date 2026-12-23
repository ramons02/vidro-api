package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-08 (T006): busca por id. */
class TipologiaBuscaTest extends TipologiaTesteBase {

    @Test
    void existente_responde_200() throws Exception {
        long id = jdbc.queryForObject("SELECT id FROM tipologias WHERE nome = 'Box de canto'", Long.class);
        MvcResult r = chamar(get("/api/tipologias/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("nome").asString()).isEqualTo("Box de canto");
        assertThat(corpo(r).get("dados").get("folhas").asInt()).isEqualTo(3);
    }

    @Test
    void inexistente_responde_404_com_mensagem() throws Exception {
        MvcResult r = chamar(get("/api/tipologias/999999"));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Tipologia não encontrada.");
    }

    @Test
    void inativa_responde_404() throws Exception {
        long id = inserirPropriaVidro("Inativa");
        jdbc.update("UPDATE tipologias SET ativo = false WHERE id = ?", id);
        MvcResult r = chamar(get("/api/tipologias/" + id));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Tipologia não encontrada.");
    }
}
