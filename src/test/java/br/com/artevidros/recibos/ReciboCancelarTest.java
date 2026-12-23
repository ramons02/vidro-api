package br.com.artevidros.recibos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.contratos.DocumentosTesteBase;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-27 (T020): cancelar e reativar recibo. FR-007. */
class ReciboCancelarTest extends DocumentosTesteBase {

    @Test
    void cancelarTiraDaSomaENaoReaproveitaONumero() throws Exception {
        JsonNode a = recibo("4000.00");
        int numeroA = a.get("numero").asInt();
        assertThat(status(alternarReciboBruto(a.get("id").asLong()))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT ativo FROM recibos WHERE id = ?", Boolean.class, a.get("id").asLong())).isFalse();
        JsonNode b = recibo("4000.00");
        assertThat(b.get("numero").asInt()).isEqualTo(numeroA + 1);
    }

    @Test
    void reativarRespeitaOLimiteDaSoma() throws Exception {
        long a = recibo("4000.00").get("id").asLong();
        alternarReciboBruto(a);
        recibo("4000.00");
        MvcResult r = alternarReciboBruto(a);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A soma dos recibos não pode passar do valor do orçamento.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM recibos WHERE id = ?", Boolean.class, a)).isFalse();
    }

    @Test
    void reativarDentroDoLimiteFunciona() throws Exception {
        long a = recibo("1000.00").get("id").asLong();
        alternarReciboBruto(a);
        assertThat(status(alternarReciboBruto(a))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT ativo FROM recibos WHERE id = ?", Boolean.class, a)).isTrue();
    }

    @Test
    void reciboInexistenteRecebe404() throws Exception {
        assertThat(status(alternarReciboBruto(999999L))).isEqualTo(404);
    }

    @Test
    void reciboNaoTemRotaDeEdicao() throws Exception {
        long a = recibo("100.00").get("id").asLong();
        MvcResult put = chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/recibos/" + a),
                "{\"valor\":5}");
        assertThat(status(put)).isIn(404, 405);
        MvcResult del = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/recibos/" + a));
        assertThat(status(del)).isIn(404, 405);
        assertThat(jdbc.queryForObject("SELECT valor FROM recibos WHERE id = ?", java.math.BigDecimal.class, a))
                .isEqualByComparingTo("100.00");
        assertThat(LocalDate.now()).isNotNull();
    }
}
