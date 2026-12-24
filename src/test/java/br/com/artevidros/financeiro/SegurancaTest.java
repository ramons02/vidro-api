package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-19 (T018): rotas só do Administrador, inclusive as herdadas, e nenhum dado do cliente em log. FR-012. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaTest extends FinanceiroTesteBase {

    private MockHttpServletRequestBuilder[] rotas(long obra, long lancamento) {
        String json = "{}";
        return new MockHttpServletRequestBuilder[] {get("/api/financeiro/resumo"), get("/api/financeiro/obras"),
                get("/api/financeiro/obras/" + obra), get("/api/lancamentos"), get("/api/lancamentos/" + lancamento),
                patch("/api/lancamentos/" + lancamento + "/toggle-status"),
                post("/api/lancamentos").contentType(MediaType.APPLICATION_JSON).content(json),
                put("/api/lancamentos/" + lancamento).contentType(MediaType.APPLICATION_JSON).content(json),
                delete("/api/lancamentos/" + lancamento),
                post("/api/lancamentos/parcelas-padrao").contentType(MediaType.APPLICATION_JSON).content(json)};
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        long a = obra("3150.00");
        realizado(a, "RECEITA", "2026-03-10", "100.00");
        long id = jdbc.queryForObject("SELECT id FROM lancamentos_financeiros LIMIT 1", Long.class);
        for (MockHttpServletRequestBuilder req : rotas(a, id)) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : rotas(a, id)) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(jdbc.queryForObject("SELECT ativo FROM lancamentos_financeiros WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void nomeEDadosDoClienteNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        long a = obraDe("Zuleica Quaresma", "Janela", "3150.00");
        jdbc.update("UPDATE clientes SET telefone = '31977776666', telefone_cif = NULL WHERE nome = 'Zuleica Quaresma'");
        lancar(a, "RECEITA", hoje().toString(), "100.00");
        lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "-1");
        resumo(null, null);
        resumoBruto("x", "y");
        chamar(get("/api/financeiro/obras/" + a));
        chamar(get("/api/financeiro/obras/987654"));
        assertThat(saida.getAll()).doesNotContain("Zuleica", "Quaresma", "31977776666");
    }
}
