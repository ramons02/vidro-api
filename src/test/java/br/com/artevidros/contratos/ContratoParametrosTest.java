package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-27 (T012): parâmetros do contrato, padrões do modelo e faixas. FR-003. */
class ContratoParametrosTest extends DocumentosTesteBase {

    @Test
    void parametrosOmitidosUsamOsPadroesDoModeloVigente() throws Exception {
        salvarModeloBruto("Contrato revisado", "Valor {{valor}} entrada {{entrada_percentual}}%", "40", "20", "24");
        JsonNode c = gerarContrato("");
        assertThat(c.get("entradaPercentual").decimalValue()).isEqualByComparingTo("40");
        assertThat(c.get("prazoDiasUteis").asInt()).isEqualTo(20);
        assertThat(c.get("garantiaMeses").asInt()).isEqualTo(24);
        assertThat(c.get("valorEntrada").decimalValue()).isEqualByComparingTo("1840.00");
        assertThat(c.get("titulo").asString()).isEqualTo("Contrato revisado");
    }

    @Test
    void parametrosInformadosPrevalecemERecalculam() throws Exception {
        JsonNode c = gerarContrato(",\"entradaPercentual\":30,\"prazoDiasUteis\":45,\"garantiaMeses\":6");
        assertThat(c.get("valorEntrada").decimalValue()).isEqualByComparingTo("1380.00");
        assertThat(c.get("valorRestante").decimalValue()).isEqualByComparingTo("3220.00");
        assertThat(c.get("texto").asString()).contains("30% de entrada (R$ 1.380,00)", "45 dias úteis", "6 meses");
    }

    @Test
    void entradaZeroMostraRestanteIgualAoTotal() throws Exception {
        JsonNode c = gerarContrato(",\"entradaPercentual\":0");
        assertThat(c.get("valorEntrada").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(c.get("valorRestante").decimalValue()).isEqualByComparingTo("4600.00");
        assertThat(c.get("texto").asString()).contains("R$ 0,00");
    }

    @Test
    void faixasRecusadasComMensagemDoCampo() throws Exception {
        String[][] casos = {
            {",\"entradaPercentual\":101", "A entrada deve ficar entre 0 e 100."},
            {",\"entradaPercentual\":-1", "A entrada deve ficar entre 0 e 100."},
            {",\"prazoDiasUteis\":0", "O prazo deve ficar entre 1 e 365 dias úteis."},
            {",\"prazoDiasUteis\":366", "O prazo deve ficar entre 1 e 365 dias úteis."},
            {",\"garantiaMeses\":-1", "A garantia deve ficar entre 0 e 120 meses."},
            {",\"garantiaMeses\":121", "A garantia deve ficar entre 0 e 120 meses."}};
        for (String[] caso : casos) {
            MvcResult r = gerarContratoBruto(orcamentoId, caso[0]);
            assertThat(status(r)).as(caso[0]).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(caso[1]);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM contratos", Integer.class)).isZero();
        assertThat(status(gerarContratoBruto(orcamentoId, ",\"entradaPercentual\":100,\"prazoDiasUteis\":365,\"garantiaMeses\":0")))
                .isEqualTo(201);
    }
}
