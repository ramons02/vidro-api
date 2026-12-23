package br.com.artevidros.recibos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.contratos.DocumentosTesteBase;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-27 (T019): valor sugerido do recibo. FR-006. */
class ReciboValorSugeridoTest extends DocumentosTesteBase {

    @Test
    void semContratoESemReciboSugereCinquentaPorCento() throws Exception {
        JsonNode r = resumoRecibos();
        assertThat(r.get("valorTotal").decimalValue()).isEqualByComparingTo("4600.00");
        assertThat(r.get("somaRecibos").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(r.get("saldoSemRecibo").decimalValue()).isEqualByComparingTo("4600.00");
        assertThat(r.get("valorSugerido").decimalValue()).isEqualByComparingTo("2300.00");
        assertThat(r.get("recibos")).isEmpty();
    }

    @Test
    void comContratoSugereAEntradaDoContrato() throws Exception {
        gerarContrato(",\"entradaPercentual\":30");
        assertThat(resumoRecibos().get("valorSugerido").decimalValue()).isEqualByComparingTo("1380.00");
    }

    @Test
    void depoisDoPrimeiroReciboSugereOSaldo() throws Exception {
        recibo("1000.00");
        JsonNode r = resumoRecibos();
        assertThat(r.get("somaRecibos").decimalValue()).isEqualByComparingTo("1000.00");
        assertThat(r.get("saldoSemRecibo").decimalValue()).isEqualByComparingTo("3600.00");
        assertThat(r.get("valorSugerido").decimalValue()).isEqualByComparingTo("3600.00");
        assertThat(r.get("recibos")).hasSize(1);
    }

    @Test
    void reciboCanceladoVoltaAoPrimeiro() throws Exception {
        long id = recibo("1000.00").get("id").asLong();
        alternarReciboBruto(id);
        JsonNode r = resumoRecibos();
        assertThat(r.get("somaRecibos").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(r.get("valorSugerido").decimalValue()).isEqualByComparingTo("2300.00");
        assertThat(r.get("recibos")).hasSize(1);
        assertThat(r.get("recibos").get(0).get("ativo").asBoolean()).isFalse();
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        assertThat(status(resumoRecibosBruto(999999L))).isEqualTo(404);
    }

    @Test
    void dataDeHojeNaoEFutura() throws Exception {
        assertThat(status(reciboBruto(orcamentoId, "1.00", "Entrada", LocalDate.now().toString()))).isEqualTo(201);
    }
}
