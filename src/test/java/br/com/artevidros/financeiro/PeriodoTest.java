package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.YearMonth;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T015): período padrão (mês atual), atalhos do app e período inválido. FR-001. */
class PeriodoTest extends FinanceiroTesteBase {

    @Test
    void semParametrosUsaOMesAtual() throws Exception {
        long a = obra("10000.00");
        YearMonth atual = YearMonth.from(hoje());
        realizado(a, "RECEITA", atual.atDay(1).toString(), "100.00");
        realizado(a, "RECEITA", atual.minusMonths(1).atEndOfMonth().toString(), "50.00");
        JsonNode r = resumo(null, null);
        assertThat(r.get("periodo").get("de").asString()).isEqualTo(atual.atDay(1).toString());
        assertThat(r.get("periodo").get("ate").asString()).isEqualTo(atual.atEndOfMonth().toString());
        assertThat(r.get("receitas").asString()).isEqualTo("100.00");
    }

    @Test
    void atalhosMesAnteriorENoventaDiasIncluemOsLimites() throws Exception {
        long a = obra("10000.00");
        YearMonth atual = YearMonth.from(hoje());
        YearMonth anterior = atual.minusMonths(1);
        realizado(a, "RECEITA", anterior.atDay(15).toString(), "10.00");
        realizado(a, "RECEITA", atual.atDay(1).toString(), "5.00");
        realizado(a, "RECEITA", hoje().minusDays(91).toString(), "40.00");
        assertThat(resumo(anterior.atDay(1).toString(), anterior.atEndOfMonth().toString()).get("receitas").asString())
                .isEqualTo("10.00");
        assertThat(resumo(hoje().minusDays(90).toString(), hoje().toString()).get("receitas").asString()).isEqualTo("15.00");
        JsonNode ano = resumo(hoje().getYear() + "-01-01", hoje().getYear() + "-12-31");
        assertThat(ano.get("periodo").get("de").asString()).isEqualTo(hoje().getYear() + "-01-01");
    }

    @Test
    void periodoInvalidoRecebe400() throws Exception {
        for (String[] p : new String[][] {{"2026-12-31", "2026-01-01"}, {"2026-13-01", "2026-12-31"}, {"abc", "2026-12-31"},
                {"2026-01-01", "x"}}) {
            var r = resumoBruto(p[0], p[1]);
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Período inválido.");
        }
        assertThat(status(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/financeiro/resumo?de=2026-01-01")))).isEqualTo(400);
    }

    @Test
    void mensagemDeSucesso() throws Exception {
        var r = resumoBruto("2026-01-01", "2026-12-31");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Resumo financeiro calculado.");
    }
}
