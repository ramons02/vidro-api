package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T007): lucro por obra, prejuízo e ordenação do maior para o menor. FR-006 e CA-4. */
class LucroPorObraTest extends FinanceiroTesteBase {

    @Test
    void lucroPorObraComPrejuizoEOrdenacao() throws Exception {
        long alfa = obraDe("Construtora Alfa", "Sacada", "12400.00");
        long padaria = obraDe("Padaria Central", "Porta de vidro temperado", "2300.00");
        long beta = obraDe("Cliente Beta", "Guarda-corpo", "5000.00");
        realizado(alfa, "RECEITA", "2026-05-02", "12400.00");
        realizado(alfa, "DESPESA", "2026-05-03", "7100.00");
        realizado(padaria, "RECEITA", "2026-05-04", "2300.00");
        realizado(padaria, "DESPESA", "2026-05-05", "2450.00");
        realizado(beta, "RECEITA", "2026-05-06", "1500.00");
        realizado(beta, "DESPESA", "2026-05-07", "670.00");
        JsonNode lista = resumo("2026-05-01", "2026-05-31").get("lucroPorObra");
        assertThat(lista).hasSize(3);
        assertThat(lista.get(0).get("orcamentoId").asLong()).isEqualTo(alfa);
        assertThat(lista.get(0).get("lucro").asString()).isEqualTo("5300.00");
        assertThat(lista.get(0).get("receita").asString()).isEqualTo("12400.00");
        assertThat(lista.get(0).get("custo").asString()).isEqualTo("7100.00");
        assertThat(lista.get(0).get("prejuizo").asBoolean()).isFalse();
        assertThat(lista.get(0).get("cliente").asString()).isEqualTo("Construtora Alfa");
        assertThat(lista.get(1).get("orcamentoId").asLong()).isEqualTo(beta);
        assertThat(lista.get(1).get("lucro").asString()).isEqualTo("830.00");
        assertThat(lista.get(2).get("orcamentoId").asLong()).isEqualTo(padaria);
        assertThat(lista.get(2).get("lucro").asString()).isEqualTo("-150.00");
        assertThat(lista.get(2).get("prejuizo").asBoolean()).isTrue();
        assertThat(lista.get(0).get("numero").asString()).matches("#\\d{4}");
    }

    @Test
    void obraSemMovimentoNoPeriodoNaoAparece() throws Exception {
        long a = obra("1000.00");
        realizado(a, "RECEITA", "2026-04-02", "100.00");
        assertThat(resumo("2026-05-01", "2026-05-31").get("lucroPorObra")).isEmpty();
    }
}
