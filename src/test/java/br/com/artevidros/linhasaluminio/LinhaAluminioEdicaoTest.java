package br.com.artevidros.linhasaluminio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.OffsetDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-07 (T007): edição. FR-006, FR-007, CA-4, SC-005. */
class LinhaAluminioEdicaoTest extends LinhaTesteBase {

    @Test
    void editaOsValoresEAtualizaADataDeAtualizacao() throws Exception {
        long id = cadastrar("Suprema 25", "38.00", "3", "4").get("id").asLong();
        jdbc.update("UPDATE linhas_aluminio SET data_hora_atualizacao = now() - interval '1 day' WHERE id = ?", id);
        OffsetDateTime antes = jdbc.queryForObject("SELECT data_hora_atualizacao FROM linhas_aluminio WHERE id = ?",
                OffsetDateTime.class, id);
        MvcResult r = chamarJson(put("/api/linhas-aluminio/" + id), corpo("Suprema 25", "40.5", "3.5", "4.5"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Linha atualizada.");
        assertThat(corpo(r).get("dados").get("descontoAlturaCm").asString()).isEqualTo("4.5");
        assertThat(corpo(r).get("dados").get("precoMetro").asString()).isEqualTo("40.50");
        assertThat(jdbc.queryForObject("SELECT data_hora_atualizacao FROM linhas_aluminio WHERE id = ?",
                OffsetDateTime.class, id)).isAfter(antes);
    }

    @Test
    void mesmoNomeDaPropriaLinhaEPermitidoENomeDeOutraRecebe422() throws Exception {
        long id = cadastrar("Suprema 25", "38", "3", "4").get("id").asLong();
        cadastrar("Gold 30", "38", "3", "4");
        assertThat(status(chamarJson(put("/api/linhas-aluminio/" + id), corpo("SUPREMA 25", "38", "3", "4")))).isEqualTo(200);
        MvcResult r = chamarJson(put("/api/linhas-aluminio/" + id), corpo("gold 30", "38", "3", "4"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Já existe uma linha com esse nome.");
    }

    @Test
    void validaDeNovoEDevolve404() throws Exception {
        long id = cadastrar("Suprema 25", "38", "3", "4").get("id").asLong();
        assertThat(status(chamarJson(put("/api/linhas-aluminio/" + id), corpo("Suprema 25", "38", "-1", "4")))).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT trespasse_cm FROM linhas_aluminio WHERE id = ?", java.math.BigDecimal.class, id))
                .isEqualByComparingTo("3");
        assertThat(status(chamarJson(put("/api/linhas-aluminio/999999"), corpo("A", "1", "1", "1")))).isEqualTo(404);
    }
}
