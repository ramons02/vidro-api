package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T005): receita prevista e lançamento excluído não entram em nenhuma soma. FR-002 e FR-009. */
class SomenteRealizadoTest extends FinanceiroTesteBase {

    @Test
    void casoDeReferenciaDoResumo() throws Exception {
        long a = obra("40000.00");
        realizado(a, "RECEITA", "2026-03-10", "38450.00");
        realizado(a, "DESPESA", "2026-03-12", "21900.00");
        JsonNode r = resumo("2026-03-01", "2026-03-31");
        assertThat(r.get("receitas").asString()).isEqualTo("38450.00");
        assertThat(r.get("despesas").asString()).isEqualTo("21900.00");
        assertThat(r.get("lucro").asString()).isEqualTo("16550.00");
        assertThat(r.get("margemPercentual").asString()).isEqualTo("43.0");
    }

    @Test
    void previstaNaoEntraNoResultado() throws Exception {
        long a = obra("3150.00");
        realizado(a, "RECEITA", "2026-03-10", "1000.00");
        prevista(a, "2026-03-20", "2150.00");
        JsonNode r = resumo("2026-03-01", "2026-03-31");
        assertThat(r.get("receitas").asString()).isEqualTo("1000.00");
        assertThat(r.get("lucro").asString()).isEqualTo("1000.00");
    }

    @Test
    void excluidoNaoEntraEmNenhumaSoma() throws Exception {
        long a = obra("3150.00");
        realizado(a, "RECEITA", "2026-03-10", "1000.00");
        realizado(a, "DESPESA", "2026-03-11", "300.00");
        jdbc.update("UPDATE lancamentos_financeiros SET ativo = false WHERE orcamento_id = ?", a);
        JsonNode r = resumo("2026-03-01", "2026-03-31");
        assertThat(r.get("receitas").asString()).isEqualTo("0.00");
        assertThat(r.get("despesas").asString()).isEqualTo("0.00");
        assertThat(r.get("margemPercentual").isNull()).isTrue();
        assertThat(r.get("lucroPorObra")).isEmpty();
        assertThat(r.get("saldoPendente").get(0).get("recebido").asString()).isEqualTo("0.00");
    }

    @Test
    void lancamentoForaDoPeriodoNaoEntra() throws Exception {
        long a = obra("3150.00");
        realizado(a, "RECEITA", "2026-02-28", "500.00");
        realizado(a, "RECEITA", "2026-03-01", "100.00");
        realizado(a, "RECEITA", "2026-03-31", "200.00");
        realizado(a, "RECEITA", "2026-04-01", "700.00");
        assertThat(resumo("2026-03-01", "2026-03-31").get("receitas").asString()).isEqualTo("300.00");
    }
}
