package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T008): a soma por obra fecha com os totais do período. SC-004. */
class SomaPorObraTest extends FinanceiroTesteBase {

    @Test
    void somaDoLucroEDaReceitaPorObraIgualAosTotais() throws Exception {
        long a = obraDe("Cliente A", "Janela", "3000.00");
        long b = obraDe("Cliente B", "Porta", "2000.00");
        long c = obraDe("Cliente C", "Box", "1000.10");
        realizado(a, "RECEITA", "2026-06-02", "1234.56");
        realizado(a, "DESPESA", "2026-06-03", "300.33");
        realizado(b, "RECEITA", "2026-06-04", "999.99");
        realizado(b, "DESPESA", "2026-06-05", "1200.07");
        realizado(c, "RECEITA", "2026-06-06", "0.01");
        JsonNode r = resumo("2026-06-01", "2026-06-30");
        BigDecimal lucro = BigDecimal.ZERO;
        BigDecimal receita = BigDecimal.ZERO;
        BigDecimal custo = BigDecimal.ZERO;
        for (JsonNode o : r.get("lucroPorObra")) {
            lucro = lucro.add(new BigDecimal(o.get("lucro").asString()));
            receita = receita.add(new BigDecimal(o.get("receita").asString()));
            custo = custo.add(new BigDecimal(o.get("custo").asString()));
        }
        assertThat(lucro).isEqualByComparingTo(new BigDecimal(r.get("lucro").asString()));
        assertThat(receita).isEqualByComparingTo(new BigDecimal(r.get("receitas").asString()));
        assertThat(custo).isEqualByComparingTo(new BigDecimal(r.get("despesas").asString()));
        assertThat(r.get("lucro").asString()).isEqualTo("734.16");
    }
}
