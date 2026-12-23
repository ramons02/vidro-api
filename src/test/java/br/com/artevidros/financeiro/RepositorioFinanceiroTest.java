package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import tools.jackson.databind.JsonNode;

/** HU-19 (T019): restrições do banco, somas em NUMERIC sem perda e desempenho com 2.000 lançamentos. FR-004 e SC-001. */
class RepositorioFinanceiroTest extends FinanceiroTesteBase {

    private void inserir(long obra, String tipo, String situacao, String data, String venc, String valor) {
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento, vencimento, valor, usuario_id)"
                + " VALUES (?, ?, ?, ?::date, ?::date, ?::numeric, ?)", obra, tipo, situacao, data, venc, valor, usuarioId());
    }

    @Test
    void checksDePrevistoERealizado() throws Exception {
        long a = obra("100.00");
        assertThatThrownBy(() -> inserir(a, "DESPESA", "PREVISTO", null, "2099-01-01", "10.00")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir(a, "RECEITA", "PREVISTO", null, null, "10.00")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir(a, "RECEITA", "PREVISTO", "2026-01-01", "2099-01-01", "10.00")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir(a, "RECEITA", "REALIZADO", null, null, "10.00")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir(a, "RECEITA", "REALIZADO", "2026-01-01", null, "0")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir(a, "RECEITA", "REALIZADO", "2026-01-01", null, "-1")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> inserir(a, "OUTRO", "REALIZADO", "2026-01-01", null, "1")).isInstanceOf(DataIntegrityViolationException.class);
        inserir(a, "RECEITA", "PREVISTO", null, "2099-01-01", "10.00");
        inserir(a, "DESPESA", "REALIZADO", "2026-01-01", null, "10.00");
        assertThat(totalLancamentos(a)).isEqualTo(2);
    }

    @Test
    void somasEmNumericSemPerdaDeCentavos() throws Exception {
        long a = obra("100.00");
        for (int i = 0; i < 300; i++) {
            realizado(a, "RECEITA", "2026-03-10", "0.10");
            realizado(a, "DESPESA", "2026-03-10", "0.07");
        }
        JsonNode r = resumo("2026-03-01", "2026-03-31");
        assertThat(r.get("receitas").asString()).isEqualTo("30.00");
        assertThat(r.get("despesas").asString()).isEqualTo("21.00");
        assertThat(r.get("lucro").asString()).isEqualTo("9.00");
        assertThat(new BigDecimal(r.get("margemPercentual").asString())).isEqualByComparingTo("30.0");
    }

    @Test
    void resumoComDoisMilLancamentosResponde() throws Exception {
        long a = obra("999999.00");
        jdbc.update("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento, valor, usuario_id)"
                + " SELECT ?, CASE WHEN g % 2 = 0 THEN 'RECEITA' ELSE 'DESPESA' END, 'REALIZADO',"
                + " date '2026-03-01' + (g % 28), 10.00, ? FROM generate_series(1, 2000) g", a, usuarioId());
        long inicio = System.nanoTime();
        var r = resumoBruto("2026-03-01", "2026-03-31");
        long ms = (System.nanoTime() - inicio) / 1_000_000;
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("receitas").asString()).isEqualTo("10000.00");
        assertThat(ms).as("tempo do resumo em ms").isLessThan(2000);
    }
}
