package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T014): edição e exclusão lógica idempotente com recálculo. FR-009 e CA-6. */
class EdicaoExclusaoTest extends FinanceiroTesteBase {

    private String de() {
        return hoje().withDayOfMonth(1).toString();
    }

    @Test
    void editarRecalculaOsTotais() throws Exception {
        long a = obra("3150.00");
        long id = lancar(a, "RECEITA", hoje().toString(), "925.00").get("id").asLong();
        var r = editarBruto(id, corpoLancamento(a, "RECEITA", "REALIZADO", hoje().toString(), null, "1000.00", "Ajuste"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Lançamento atualizado.");
        assertThat(corpo(r).get("dados").get("descricao").asString()).isEqualTo("Ajuste");
        assertThat(resumo(de(), hoje().toString()).get("receitas").asString()).isEqualTo("1000.00");
    }

    @Test
    void editarComDadoInvalidoOuInexistente() throws Exception {
        long a = obra("3150.00");
        long id = lancar(a, "RECEITA", hoje().toString(), "925.00").get("id").asLong();
        assertThat(status(editarBruto(id, corpoLancamento(a, "RECEITA", "REALIZADO", hoje().toString(), null, "0", null)))).isEqualTo(400);
        var r = editarBruto(999999L, corpoLancamento(a, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00", null));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Lançamento não encontrado.");
        assertThat(resumo(de(), hoje().toString()).get("receitas").asString()).isEqualTo("925.00");
    }

    @Test
    void excluirEIdempotenteERecalcula() throws Exception {
        long a = obra("3150.00");
        long id = lancar(a, "RECEITA", hoje().toString(), "925.00").get("id").asLong();
        lancar(a, "DESPESA", hoje().toString(), "100.00");
        var r = excluirBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Lançamento excluído.");
        assertThat(status(excluirBruto(id))).isEqualTo(200);
        JsonNode resumo = resumo(de(), hoje().toString());
        assertThat(resumo.get("receitas").asString()).isEqualTo("0.00");
        assertThat(resumo.get("lucro").asString()).isEqualTo("-100.00");
        assertThat(jdbc.queryForObject("SELECT ativo FROM lancamentos_financeiros WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(status(excluirBruto(999999L))).isEqualTo(404);
    }

    @Test
    void editarLancamentoExcluidoRecusa() throws Exception {
        long a = obra("3150.00");
        long id = lancar(a, "RECEITA", hoje().toString(), "925.00").get("id").asLong();
        excluirBruto(id);
        var r = editarBruto(id, corpoLancamento(a, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00", null));
        assertThat(status(r)).isEqualTo(404);
    }

    @Test
    void excluirParcelaDevolveOSaldo() throws Exception {
        long a = obra("3150.00");
        var parcelas = corpo(parcelasBruto(a, 50, "2099-01-01", "2099-02-01")).get("dados");
        excluirBruto(parcelas.get(0).get("id").asLong());
        JsonNode saldo = resumo(de(), hoje().toString()).get("saldoPendente").get(0);
        assertThat(saldo.get("proximoVencimento").asString()).isEqualTo("2099-02-01");
        assertThat(status(chamar(get("/api/lancamentos/" + parcelas.get(1).get("id").asLong())))).isEqualTo(200);
    }
}
