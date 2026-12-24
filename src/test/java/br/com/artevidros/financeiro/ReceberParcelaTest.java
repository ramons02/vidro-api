package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T011): receber transforma a prevista em realizada e o saldo diminui. FR-008. */
class ReceberParcelaTest extends FinanceiroTesteBase {

    @Test
    void receberViraRealizadaComDataEOSaldoDiminui() throws Exception {
        long a = obra("3150.00");
        JsonNode parcelas = corpo(parcelasBruto(a, 50, "2026-12-23", "2099-01-05")).get("dados");
        long entrada = parcelas.get(0).get("id").asLong();
        String data = hoje().toString();
        var r = editarBruto(entrada, corpoLancamento(a, "RECEITA", "REALIZADO", data, null, "1575.00", "Entrada"));
        assertThat(status(r)).isEqualTo(200);
        JsonNode dto = corpo(r).get("dados");
        assertThat(dto.get("situacao").asString()).isEqualTo("REALIZADO");
        assertThat(dto.get("dataLancamento").asString()).isEqualTo(data);
        assertThat(dto.get("vencimento").asString()).as("mantém o vencimento original").isEqualTo("2026-12-23");
        JsonNode saldo = resumo("2026-01-01", "2099-12-31").get("saldoPendente").get(0);
        assertThat(saldo.get("recebido").asString()).isEqualTo("1575.00");
        assertThat(saldo.get("saldo").asString()).isEqualTo("1575.00");
        assertThat(saldo.get("proximoVencimento").asString()).isEqualTo("2099-01-05");
    }

    @Test
    void receberSemDataRecusa() throws Exception {
        long a = obra("3150.00");
        long entrada = corpo(parcelasBruto(a, 50, "2026-12-23", "2099-01-05")).get("dados").get(0).get("id").asLong();
        var r = editarBruto(entrada, corpoLancamento(a, "RECEITA", "REALIZADO", null, null, "1575.00", null));
        assertThat(status(r)).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT situacao FROM lancamentos_financeiros WHERE id = ?", String.class, entrada))
                .isEqualTo("PREVISTO");
    }
}
