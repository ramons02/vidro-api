package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.financeiro.FinanceiroResumoService;
import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

/** HU-19 (T009, parte pura): saldo mínimo zero e vencimento. FR-007. */
class SaldoPendenteTest extends FinanceiroTesteBase {
    @org.springframework.beans.factory.annotation.Autowired
    FinanceiroResumoService totalAReceber;


    @Test
    void saldoEValorDaObraMenosRecebido() {
        assertThat(ResumoFinanceiroCalculator.saldoPendente(new BigDecimal("3150.00"), new BigDecimal("1575.00")))
                .isEqualTo(new BigDecimal("1575.00"));
    }

    @Test
    void recebidoAcimaDaObraFicaComSaldoZero() {
        BigDecimal saldo = ResumoFinanceiroCalculator.saldoPendente(new BigDecimal("1000.00"), new BigDecimal("1200.00"));
        assertThat(saldo).isEqualTo(new BigDecimal("0.00"));
    }

    @Test
    void vencidoSoQuandoAnteriorAHoje() {
        LocalDate hoje = LocalDate.of(2026, 12, 23);
        assertThat(ResumoFinanceiroCalculator.vencido(LocalDate.of(2026, 12, 22), hoje)).isTrue();
        assertThat(ResumoFinanceiroCalculator.vencido(hoje, hoje)).isFalse();
        assertThat(ResumoFinanceiroCalculator.vencido(null, hoje)).isFalse();
    }

    @Test
    void listaComSaldoVencimentoEOrdenacao() throws Exception {
        long a = obraDe("Ana Paula Lima", "Janela 4 folhas", "3150.00");
        long b = obraDe("Cliente B", "Porta", "2000.00");
        long c = obraDe("Cliente C", "Box", "1000.00");
        long d = obraDe("Cliente D", "Sacada", "800.00");
        realizado(a, "RECEITA", "2026-03-10", "1575.00");
        prevista(a, "2099-01-05", "1575.00");
        prevista(b, "2020-01-10", "2000.00");
        realizado(c, "RECEITA", "2026-03-10", "1200.00");
        JsonNode lista = resumo("2026-03-01", "2026-03-31").get("saldoPendente");
        assertThat(lista).hasSize(3);
        assertThat(lista.get(0).get("orcamentoId").asLong()).isEqualTo(b);
        assertThat(lista.get(0).get("vencido").asBoolean()).isTrue();
        assertThat(lista.get(0).get("saldo").asString()).isEqualTo("2000.00");
        assertThat(lista.get(1).get("orcamentoId").asLong()).isEqualTo(a);
        assertThat(lista.get(1).get("valorObra").asString()).isEqualTo("3150.00");
        assertThat(lista.get(1).get("recebido").asString()).isEqualTo("1575.00");
        assertThat(lista.get(1).get("saldo").asString()).isEqualTo("1575.00");
        assertThat(lista.get(1).get("proximoVencimento").asString()).isEqualTo("2099-01-05");
        assertThat(lista.get(1).get("vencido").asBoolean()).isFalse();
        assertThat(lista.get(2).get("orcamentoId").asLong()).isEqualTo(d);
        assertThat(lista.get(2).get("proximoVencimento").isNull()).isTrue();
        assertThat(porObra(lista, c)).as("obra com receitas acima do valor sai da lista").isNull();
    }

    @Test
    void totalAReceberIgualASomaDaLista() throws Exception {
        long a = obraDe("Cliente A", "Janela", "3150.00");
        long b = obraDe("Cliente B", "Porta", "1000.50");
        realizado(a, "RECEITA", "2026-03-10", "1000.00");
        JsonNode lista = resumo("2026-03-01", "2026-03-31").get("saldoPendente");
        java.math.BigDecimal soma = java.math.BigDecimal.ZERO;
        for (JsonNode o : lista) {
            soma = soma.add(new BigDecimal(o.get("saldo").asString()));
        }
        assertThat(soma).isEqualByComparingTo("3150.50");
        assertThat(totalAReceber.totalAReceber()).isEqualByComparingTo(soma);
        assertThat(b).isPositive();
    }
}
