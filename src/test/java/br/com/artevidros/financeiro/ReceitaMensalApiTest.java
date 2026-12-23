package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T006, API): seis meses independentes do período escolhido. FR-003 e CA-2. */
class ReceitaMensalApiTest extends FinanceiroTesteBase {

    @Test
    void seisMesesIndependentesDoPeriodo() throws Exception {
        long a = obra("90000.00");
        YearMonth atual = YearMonth.from(hoje());
        realizado(a, "RECEITA", atual.atDay(1).toString(), "9000.00");
        realizado(a, "RECEITA", atual.minusMonths(5).atDay(10).toString(), "4000.00");
        realizado(a, "RECEITA", atual.minusMonths(6).atDay(10).toString(), "999.00");
        realizado(a, "DESPESA", atual.minusMonths(2).atDay(10).toString(), "500.00");
        prevista(a, atual.minusMonths(1).atDay(10).toString(), "700.00");
        JsonNode r = resumo("2020-01-01", "2020-01-31");
        JsonNode meses = r.get("receitaMensal");
        assertThat(meses).hasSize(6);
        assertThat(meses.get(0).get("mes").asString()).isEqualTo(atual.minusMonths(5).toString());
        assertThat(meses.get(5).get("mes").asString()).isEqualTo(atual.toString());
        assertThat(meses.get(0).get("receita").asString()).isEqualTo("4000.00");
        assertThat(meses.get(1).get("receita").asString()).isEqualTo("0.00");
        assertThat(meses.get(4).get("receita").asString()).isEqualTo("0.00");
        assertThat(meses.get(5).get("receita").asString()).isEqualTo("9000.00");
    }
}
