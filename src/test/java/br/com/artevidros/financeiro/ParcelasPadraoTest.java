package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator;
import br.com.artevidros.business.financeiro.ResumoFinanceiroCalculator.Parcelas;
import java.math.BigDecimal;
import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

/** HU-19 (T010, parte pura): arredondamento das parcelas padrão. FR-008. */
class ParcelasPadraoTest extends FinanceiroTesteBase {

    @Test
    void divideAoMeio() {
        Parcelas p = ResumoFinanceiroCalculator.parcelasPadrao(new BigDecimal("3150.00"), 50);
        assertThat(p.entrada()).isEqualTo(new BigDecimal("1575.00"));
        assertThat(p.restante()).isEqualTo(new BigDecimal("1575.00"));
    }

    @Test
    void entradaArredondaMeioParaCimaERestanteFechaASoma() {
        Parcelas p = ResumoFinanceiroCalculator.parcelasPadrao(new BigDecimal("1850.01"), 50);
        assertThat(p.entrada()).isEqualTo(new BigDecimal("925.01"));
        assertThat(p.restante()).isEqualTo(new BigDecimal("925.00"));
    }

    @Test
    void outroPercentual() {
        Parcelas p = ResumoFinanceiroCalculator.parcelasPadrao(new BigDecimal("1000.00"), 30);
        assertThat(p.entrada()).isEqualTo(new BigDecimal("300.00"));
        assertThat(p.restante()).isEqualTo(new BigDecimal("700.00"));
    }

    @Test
    void geraDuasReceitasPrevistas() throws Exception {
        long a = obra("3150.00");
        var r = parcelasBruto(a, null, "2026-12-23", "2027-01-05");
        assertThat(status(r)).isEqualTo(201);
        JsonNode dados = corpo(r).get("dados");
        assertThat(dados).hasSize(2);
        assertThat(dados.get(0).get("valor").asString()).isEqualTo("1575.00");
        assertThat(dados.get(1).get("valor").asString()).isEqualTo("1575.00");
        assertThat(dados.get(0).get("situacao").asString()).isEqualTo("PREVISTO");
        assertThat(dados.get(0).get("tipo").asString()).isEqualTo("RECEITA");
        assertThat(dados.get(0).get("vencimento").asString()).isEqualTo("2026-12-23");
        assertThat(dados.get(1).get("vencimento").asString()).isEqualTo("2027-01-05");
        assertThat(totalLancamentos(a)).isEqualTo(2);
    }

    @Test
    void arredondaAEntradaERestanteFechaASoma() throws Exception {
        long a = obra("1850.01");
        JsonNode dados = corpo(parcelasBruto(a, 50, "2026-12-23", "2027-01-05")).get("dados");
        assertThat(dados.get(0).get("valor").asString()).isEqualTo("925.01");
        assertThat(dados.get(1).get("valor").asString()).isEqualTo("925.00");
    }

    @Test
    void percentualForaDeUmANoventaENoveRecusa() throws Exception {
        long a = obra("3150.00");
        for (int p : new int[] {0, 100, -5, 150}) {
            var r = parcelasBruto(a, p, "2026-12-23", "2027-01-05");
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O percentual da entrada deve ficar entre 1 e 99.");
        }
        assertThat(totalLancamentos(a)).isZero();
    }

    @Test
    void obraComReceitaRecusaComMensagem() throws Exception {
        long a = obra("3150.00");
        realizado(a, "RECEITA", "2026-03-10", "100.00");
        var r = parcelasBruto(a, 50, "2026-12-23", "2027-01-05");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Esta obra já tem receitas lançadas.");
        long b = obra("3150.00");
        assertThat(status(parcelasBruto(b, 50, "2026-12-23", "2027-01-05"))).isEqualTo(201);
        assertThat(status(parcelasBruto(b, 50, "2026-12-23", "2027-01-05"))).isEqualTo(422);
        assertThat(totalLancamentos(b)).isEqualTo(2);
    }

    @Test
    void obraNaoAprovadaRecusa() throws Exception {
        long rascunho = criar(corpoPadrao()).get("id").asLong();
        assertThat(status(parcelasBruto(rascunho, 50, "2026-12-23", "2027-01-05"))).isEqualTo(422);
    }
}
