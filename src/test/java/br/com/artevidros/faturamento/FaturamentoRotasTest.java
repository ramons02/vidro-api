package br.com.artevidros.faturamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-31 (T004): limites, vendas externas, autorização e log. FR-005, FR-006, FR-008, CA-5 a CA-7. */
@ExtendWith(OutputCaptureExtension.class)
class FaturamentoRotasTest extends FaturamentoTesteBase {
    private static String venda(String data, String valor, String descricao) {
        return "{\"data\":" + (data == null ? "null" : "\"" + data + "\"") + ",\"valor\":" + (valor == null ? "null" : "\"" + valor + "\"")
                + ",\"descricao\":" + (descricao == null ? "null" : "\"" + descricao + "\"") + "}";
    }

    private long criar(String data, String valor, String descricao) throws Exception {
        return corpo(chamarJson(post("/api/faturamento/vendas-externas"), venda(data, valor, descricao))).get("dados").get("id").asLong();
    }

    @Test
    void limiteDoAnoMudaOPercentual() throws Exception {
        recebido("40500.00", "2026-05-05");
        assertThat(faturamento("").get("percentual").asString()).isEqualTo("50.0");
        MvcResult r = chamarJson(put("/api/faturamento/limites/2026"), "{\"valor\":\"50000.00\"}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Limite salvo.");
        JsonNode d = faturamento("");
        assertThat(d.get("limite").asString()).isEqualTo("50000.00");
        assertThat(d.get("percentual").asString()).isEqualTo("81.0");
        assertThat(d.get("aviso").asString()).isEqualTo("ATENCAO");
    }

    @Test
    void limiteDeAnoNovoEhCriado() throws Exception {
        assertThat(status(chamarJson(put("/api/faturamento/limites/2029"), "{\"valor\":\"150000.00\"}"))).isEqualTo(200);
        assertThat(faturamento("?ano=2029").get("limite").asString()).isEqualTo("150000.00");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM limites_mei WHERE ano = 2029", Integer.class)).isEqualTo(1);
    }

    @Test
    void limiteInvalidoDevolve400() throws Exception {
        for (String corpo : new String[] {"{\"valor\":\"0\"}", "{\"valor\":\"-5\"}", "{}", "{\"valor\":null}"}) {
            MvcResult r = chamarJson(put("/api/faturamento/limites/2026"), corpo);
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe um valor maior que zero.");
        }
        assertThat(status(chamarJson(put("/api/faturamento/limites/1800"), "{\"valor\":\"10\"}"))).isEqualTo(400);
        assertThat(faturamento("").get("limite").asString()).isEqualTo("81000.00");
    }

    @Test
    void vendaExternaEntraNoAnoDaData() throws Exception {
        MvcResult r = chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-07-01", "1200.505", "Box de banheiro"));
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Venda registrada.");
        assertThat(corpo(r).get("dados").get("valor").asString()).isEqualTo("1200.51");
        assertThat(faturamento("").get("faturamento").asString()).isEqualTo("1200.51");
        assertThat(faturamento("?ano=2027").get("faturamento").asString()).isEqualTo("0.00");
        JsonNode lista = corpo(chamar(get("/api/faturamento/vendas-externas?ano=2026"))).get("dados");
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("descricao").asString()).isEqualTo("Box de banheiro");
        assertThat(lista.get(0).get("data").asString()).isEqualTo("2026-07-01");
        assertThat(corpo(chamar(get("/api/faturamento/vendas-externas?ano=2027"))).get("dados")).isEmpty();
    }

    @Test
    void listaSemAnoUsaOCorrenteESoAtivas() throws Exception {
        long a = criar("2026-01-01", "10.00", "A");
        criar("2026-02-01", "20.00", "B");
        chamar(delete("/api/faturamento/vendas-externas/" + a));
        JsonNode lista = corpo(chamar(get("/api/faturamento/vendas-externas"))).get("dados");
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("descricao").asString()).isEqualTo("B");
    }

    @Test
    void editarERecalcular() throws Exception {
        long id = criar("2026-07-01", "1000.00", "Original");
        fixar(java.time.LocalDateTime.of(2027, 6, 1, 10, 0));
        MvcResult r = chamarJson(put("/api/faturamento/vendas-externas/" + id), venda("2027-01-05", "2500.00", "Corrigida"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Venda salva.");
        assertThat(faturamento("?ano=2026").get("faturamento").asString()).isEqualTo("0.00");
        assertThat(faturamento("?ano=2027").get("faturamento").asString()).isEqualTo("2500.00");
    }

    @Test
    void excluirEhLogicoERecalcula() throws Exception {
        long id = criar("2026-07-01", "1000.00", "Apagar");
        MvcResult r = chamar(delete("/api/faturamento/vendas-externas/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Venda excluída.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM vendas_externas WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(faturamento("").get("faturamento").asString()).isEqualTo("0.00");
        assertThat(status(chamar(delete("/api/faturamento/vendas-externas/" + id)))).isEqualTo(404);
    }

    @Test
    void vendaInexistenteOuExcluidaNaoEditaNemApaga() throws Exception {
        MvcResult r = chamarJson(put("/api/faturamento/vendas-externas/999999"), venda("2026-01-01", "10.00", "X"));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Venda não encontrada.");
        long id = criar("2026-01-01", "10.00", "Y");
        chamar(delete("/api/faturamento/vendas-externas/" + id));
        assertThat(status(chamarJson(put("/api/faturamento/vendas-externas/" + id), venda("2026-01-01", "10.00", "Z")))).isEqualTo(404);
    }

    @Test
    void validacoesDeCampo() throws Exception {
        assertThat(status(chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-12-24", "10.00", "Amanha")))).isEqualTo(400);
        MvcResult futura = chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-12-24", "10.00", "Amanha"));
        assertThat(corpo(futura).get("mensagem").asString()).isEqualTo("A data não pode ser futura.");
        assertThat(status(chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-12-23", "10.00", "Hoje")))).isEqualTo(201);
        assertThat(corpo(chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-01-01", "0", "Zero"))).get("mensagem").asString())
                .isEqualTo("Informe um valor maior que zero.");
        assertThat(corpo(chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-01-01", null, "Nulo"))).get("mensagem").asString())
                .isEqualTo("Informe um valor maior que zero.");
        for (String desc : new String[] {null, "", "   ", "x".repeat(121)}) {
            MvcResult r = chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-01-01", "10.00", desc));
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe a descrição (até 120 caracteres).");
        }
        assertThat(status(chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-01-01", "10.00", "x".repeat(120))))).isEqualTo(201);
        assertThat(status(chamarJson(post("/api/faturamento/vendas-externas"), venda(null, "10.00", "Sem data")))).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM vendas_externas", Integer.class)).isEqualTo(2);
    }

    @Test
    void errosPorCampo() throws Exception {
        MvcResult r = chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-12-24", "0", ""));
        String erros = corpo(r).get("erros").toString();
        assertThat(erros).contains("data", "valor", "descricao");
    }

    @Test
    void semTokenNegaAcesso() throws Exception {
        assertThat(mvc.perform(get("/api/faturamento")).andReturn().getResponse().getStatus()).isIn(401, 403);
        assertThat(mvc.perform(post("/api/faturamento/vendas-externas").contentType("application/json")
                .content(venda("2026-01-01", "10.00", "X"))).andReturn().getResponse().getStatus()).isIn(401, 403);
        assertThat(mvc.perform(put("/api/faturamento/limites/2026").contentType("application/json")
                .content("{\"valor\":\"1\"}")).andReturn().getResponse().getStatus()).isIn(401, 403);
    }

    @Test
    void descricaoDasVendasNuncaVaiParaOLog(CapturedOutput saida) throws Exception {
        long id = criar("2026-01-01", "10.00", "Descricao Sigilosa Maria");
        chamar(get("/api/faturamento/vendas-externas"));
        chamarJson(put("/api/faturamento/vendas-externas/" + id), venda("2026-01-02", "11.00", "Outra Sigilosa Joao"));
        chamarJson(post("/api/faturamento/vendas-externas"), venda("2026-12-31", "10.00", "Invalida Sigilosa Ana"));
        chamar(delete("/api/faturamento/vendas-externas/" + id));
        assertThat(saida.getAll()).doesNotContain("Sigilosa");
    }
}
