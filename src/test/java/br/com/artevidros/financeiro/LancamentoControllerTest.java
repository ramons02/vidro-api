package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T013): criação e aviso de receitas acima do valor da obra, sem bloqueio. FR-004, FR-005 e CA-3. */
class LancamentoControllerTest extends FinanceiroTesteBase {

    @Test
    void criaReceitaEDespesaEAtualizaOLucroDaObra() throws Exception {
        long a = obra("3150.00");
        var r = lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "925.00");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Lançamento salvo.");
        JsonNode dto = corpo(r).get("dados");
        assertThat(dto.get("valor").asString()).isEqualTo("925.00");
        assertThat(dto.get("tipo").asString()).isEqualTo("RECEITA");
        assertThat(dto.get("orcamentoId").asLong()).isEqualTo(a);
        assertThat(dto.get("avisos")).isEmpty();
        assertThat(status(lancarBruto(a, "DESPESA", "REALIZADO", hoje().toString(), null, "310.50"))).isEqualTo(201);
        JsonNode obra = porObra(resumo(hoje().withDayOfMonth(1).toString(), hoje().toString()).get("lucroPorObra"), a);
        assertThat(obra.get("receita").asString()).isEqualTo("925.00");
        assertThat(obra.get("custo").asString()).isEqualTo("310.50");
        assertThat(obra.get("lucro").asString()).isEqualTo("614.50");
    }

    @Test
    void avisaReceitasAcimaDoValorDaObraSemBloquear() throws Exception {
        long a = obra("1000.00");
        assertThat(corpo(lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "1000.00")).get("dados").get("avisos")).isEmpty();
        var r = lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "0.01");
        assertThat(status(r)).isEqualTo(201);
        JsonNode avisos = corpo(r).get("dados").get("avisos");
        assertThat(avisos).hasSize(1);
        assertThat(avisos.get(0).asString()).isEqualTo("Receitas acima do valor da obra.");
        assertThat(totalLancamentos(a)).isEqualTo(2);
        JsonNode lista = resumo(hoje().withDayOfMonth(1).toString(), hoje().toString()).get("saldoPendente");
        assertThat(porObra(lista, a)).isNull();
    }

    @Test
    void despesaNaoGeraAviso() throws Exception {
        long a = obra("100.00");
        assertThat(corpo(lancarBruto(a, "DESPESA", "REALIZADO", hoje().toString(), null, "500.00")).get("dados").get("avisos")).isEmpty();
    }

    @Test
    void obrasELancamentosDaObraSaemNasRotasDeConsulta() throws Exception {
        long a = obra("3150.00");
        lancar(a, "RECEITA", hoje().toString(), "100.00");
        lancar(a, "DESPESA", hoje().toString(), "30.00");
        JsonNode obras = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/financeiro/obras"))).get("dados");
        assertThat(obras).hasSize(1);
        assertThat(obras.get(0).get("valorTotal").asString()).isEqualTo("3150.00");
        assertThat(obras.get(0).get("situacao").asString()).isEqualTo("EM_ANDAMENTO");
        var det = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/financeiro/obras/" + a));
        assertThat(status(det)).isEqualTo(200);
        JsonNode d = corpo(det).get("dados");
        assertThat(d.get("totais").get("receita").asString()).isEqualTo("100.00");
        assertThat(d.get("totais").get("custo").asString()).isEqualTo("30.00");
        assertThat(d.get("totais").get("lucro").asString()).isEqualTo("70.00");
        assertThat(d.get("totais").get("recebido").asString()).isEqualTo("100.00");
        assertThat(d.get("totais").get("saldo").asString()).isEqualTo("3050.00");
        assertThat(d.get("lancamentos")).hasSize(2);
        long rascunho = criar(corpoPadrao()).get("id").asLong();
        var nao = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/financeiro/obras/" + rascunho));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Obra não encontrada.");
    }
}
