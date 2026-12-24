package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-19 (T012): validação do lançamento. FR-004. */
class LancamentoValidationTest extends FinanceiroTesteBase {
    private static final String MSG_VALOR = "Informe um valor válido, com até 2 casas decimais.";

    private void recusa(MvcResult r, int status, String mensagem, long obra) throws Exception {
        assertThat(status(r)).isEqualTo(status);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
        assertThat(totalLancamentos(obra)).isZero();
    }

    @Test
    void valorZeroNegativoTresCasasAcimaDoLimiteOuTextoSaoRecusados() throws Exception {
        long a = obra("3150.00");
        for (String v : new String[] {"0", "0.00", "-10.00", "10.123", "100000000.00", "abc", "1.850,50", "", null}) {
            recusa(lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, v), 400, MSG_VALOR, a);
        }
    }

    @Test
    void limiteMaximoEDuasCasasSaoAceitos() throws Exception {
        long a = obra("3150.00");
        assertThat(status(lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "99999999.99"))).isEqualTo(201);
        assertThat(status(lancarBruto(a, "DESPESA", "REALIZADO", hoje().toString(), null, "10"))).isEqualTo(201);
        assertThat(status(lancarBruto(a, "DESPESA", "REALIZADO", hoje().toString(), null, "0.01"))).isEqualTo(201);
    }

    @Test
    void obraAusenteRecusa() throws Exception {
        recusa(lancarBruto(null, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00"), 400, "Informe a obra.", 0);
    }

    @Test
    void dataFuturaRealizadaRecusa() throws Exception {
        long a = obra("3150.00");
        recusa(lancarBruto(a, "RECEITA", "REALIZADO", hoje().plusDays(1).toString(), null, "10.00"), 422,
                "A data não pode ser futura. Use uma parcela prevista.", a);
        recusa(lancarBruto(a, "DESPESA", "REALIZADO", hoje().plusDays(1).toString(), null, "10.00"), 422,
                "A data não pode ser futura. Use uma parcela prevista.", a);
        assertThat(status(lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00"))).isEqualTo(201);
    }

    @Test
    void despesaPrevistaOuPrevistoSemVencimentoRecusa() throws Exception {
        long a = obra("3150.00");
        String msg = "Parcela prevista exige vencimento e só vale para receita.";
        recusa(lancarBruto(a, "DESPESA", "PREVISTO", null, "2099-01-01", "10.00"), 422, msg, a);
        recusa(lancarBruto(a, "RECEITA", "PREVISTO", null, null, "10.00"), 422, msg, a);
        assertThat(status(lancarBruto(a, "RECEITA", "PREVISTO", null, "2099-01-01", "10.00"))).isEqualTo(201);
    }

    @Test
    void orcamentoNaoAprovadoOuInexistenteRecusa() throws Exception {
        String msg = "O lançamento só vale para obra com orçamento Aprovado.";
        long rascunho = criar(corpoPadrao()).get("id").asLong();
        recusa(lancarBruto(rascunho, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00"), 422, msg, rascunho);
        long enviado = criar(corpoPadrao()).get("id").asLong();
        enviar(enviado);
        recusa(lancarBruto(enviado, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00"), 422, msg, enviado);
        assertThat(status(lancarBruto(987654L, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00"))).isEqualTo(422);
    }

    @Test
    void descricaoLongaTipoInvalidoOuCorpoVazioRecusa() throws Exception {
        long a = obra("3150.00");
        String longa = "x".repeat(121);
        var r = chamarJson(post("/api/lancamentos"), corpoLancamento(a, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00", longa));
        assertThat(status(r)).isEqualTo(400);
        r = chamarJson(post("/api/lancamentos"), corpoLancamento(a, "OUTRO", "REALIZADO", hoje().toString(), null, "10.00", null));
        assertThat(status(r)).isEqualTo(400);
        r = chamarJson(post("/api/lancamentos"), corpoLancamento(a, "RECEITA", "REALIZADO", null, null, "10.00", null));
        assertThat(status(r)).isEqualTo(400);
        assertThat(totalLancamentos(a)).isZero();
        String cento = "x".repeat(120);
        r = chamarJson(post("/api/lancamentos"), corpoLancamento(a, "RECEITA", "REALIZADO", hoje().toString(), null, "10.00", cento));
        assertThat(status(r)).isEqualTo(201);
    }
}
