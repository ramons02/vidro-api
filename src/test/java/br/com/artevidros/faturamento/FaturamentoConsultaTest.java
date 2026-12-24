package br.com.artevidros.faturamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-31 (T002): o que entra no total do ano. FR-001, FR-002, SC-002, CA-1 a CA-4. */
class FaturamentoConsultaTest extends FaturamentoTesteBase {

    @Test
    void somaObrasConcluidasNoAnoMaisVendasExternas() throws Exception {
        obra("10000.00", "2026-02-01");
        obra("20000.50", "2026-12-31");
        externa("2026-06-15", "5000.25");
        JsonNode d = faturamento("");
        assertThat(d.get("ano").asInt()).isEqualTo(2026);
        assertThat(d.get("faturamento").asString()).isEqualTo("35000.75");
        assertThat(d.get("limite").asString()).isEqualTo("81000.00");
        assertThat(d.get("percentual").asString()).isEqualTo("43.2");
        assertThat(d.get("restante").asString()).isEqualTo("45999.25");
        assertThat(d.get("excedente").asString()).isEqualTo("0.00");
        assertThat(d.get("aviso").asString()).isEqualTo("NENHUM");
    }

    @Test
    void conclusaoDeOutroAnoNaoEntra() throws Exception {
        obra("10000.00", "2025-12-31");
        obra("7000.00", "2027-01-01");
        externa("2025-12-31", "300.00");
        externa("2027-01-01", "400.00");
        assertThat(faturamento("").get("faturamento").asString()).isEqualTo("0.00");
        assertThat(faturamento("?ano=2027").get("faturamento").asString()).isEqualTo("7400.00");
    }

    @Test
    void obraAprovadaSemDataFicaForaDoTotalEEhInformadaAParte() throws Exception {
        obra("3000.00", null);
        obra("1500.50", null);
        obra("9000.00", "2026-05-05");
        JsonNode d = faturamento("");
        assertThat(d.get("faturamento").asString()).isEqualTo("9000.00");
        assertThat(d.get("semDataConclusao").get("quantidade").asInt()).isEqualTo(2);
        assertThat(d.get("semDataConclusao").get("valor").asString()).isEqualTo("4500.50");
    }

    @Test
    void orcamentoQueNaoEstaAprovadoOuEstaInativoNaoConta() throws Exception {
        long rascunho = orc("RASCUNHO", "5000.00", null, null);
        long enviado = orc("ENVIADO", "5000.00", null, null);
        long inativo = obra("8000.00", "2026-04-04");
        jdbc.update("UPDATE orcamentos SET ativo = false WHERE id = ?", inativo);
        assertThat(rascunho + enviado).isPositive();
        JsonNode d = faturamento("");
        assertThat(d.get("faturamento").asString()).isEqualTo("0.00");
        assertThat(d.get("semDataConclusao").get("quantidade").asInt()).isZero();
        assertThat(d.get("semDataConclusao").get("valor").asString()).isEqualTo("0.00");
    }

    @Test
    void vendaExternaExcluidaNaoConta() throws Exception {
        externa("2026-01-10", "1000.00");
        jdbc.update("UPDATE vendas_externas SET ativo = false");
        assertThat(faturamento("").get("faturamento").asString()).isEqualTo("0.00");
    }

    @Test
    void semAnoUsaOAnoCorrenteNoFusoDaEmpresa() throws Exception {
        fixar(java.time.LocalDateTime.of(2027, 1, 1, 0, 30));
        obra("1000.00", "2027-01-01");
        JsonNode d = faturamento("");
        assertThat(d.get("ano").asInt()).isEqualTo(2027);
        assertThat(d.get("faturamento").asString()).isEqualTo("1000.00");
    }

    @Test
    void anoSemLimiteUsaOUltimoAnoAnteriorCadastrado() throws Exception {
        JsonNode d = faturamento("?ano=2030");
        assertThat(d.get("limite").asString()).isEqualTo("140000.00");
        assertThat(d.get("limiteHerdadoDe").asInt()).isEqualTo(2028);
        assertThat(faturamento("?ano=2027").get("limiteHerdadoDe").isNull()).isTrue();
    }

    @Test
    void semNenhumLimiteAnteriorDevolve422() throws Exception {
        var r = chamar(get("/api/faturamento?ano=2025"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Não há limite cadastrado para esse ano.");
    }

    @Test
    void anoInvalidoDevolve400() throws Exception {
        assertThat(status(chamar(get("/api/faturamento?ano=1800")))).isEqualTo(400);
        assertThat(status(chamar(get("/api/faturamento?ano=abc")))).isEqualTo(400);
    }
}
