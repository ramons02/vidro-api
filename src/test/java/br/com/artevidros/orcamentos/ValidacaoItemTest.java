package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T011): medidas e quantidade. FR-002, FR-012, CA-2. */
class ValidacaoItemTest extends OrcamentoTesteBase {

    private MvcResult criarCom(String largura, String altura, String quantidade) throws Exception {
        String item = "{\"tipo\":\"VIDRO\",\"materialId\":" + vidroId + ",\"larguraCm\":" + largura + ",\"alturaCm\":" + altura
                + ",\"quantidade\":" + quantidade + "}";
        return criarBruto(corpoOrcamento(clienteId, "Box", null, item));
    }

    private void esperaErro(MvcResult r, String mensagem, String campo) throws Exception {
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
        JsonNode erro = corpo(r).get("erros").get(0);
        assertThat(erro.get("campo").asString()).isEqualTo(campo);
        assertThat(erro.get("mensagem").asString()).isEqualTo(mensagem);
    }

    @Test
    void larguraInvalida() throws Exception {
        for (String l : new String[] {"\"0\"", "\"0.0\"", "\"-5.0\"", "\"1000.1\"", "\"\"", "null", "\"abc\"", "\"0.04\""}) {
            esperaErro(criarCom(l, "\"100.0\"", "1"), "Informe a largura.", "itens[0].larguraCm");
        }
    }

    @Test
    void alturaInvalida() throws Exception {
        for (String a : new String[] {"\"0\"", "\"-1.0\"", "\"1000.1\"", "null", "\"x\""}) {
            esperaErro(criarCom("\"100.0\"", a, "1"), "Informe a altura.", "itens[0].alturaCm");
        }
    }

    @Test
    void quantidadeInvalida() throws Exception {
        for (String q : new String[] {"0", "-1", "1000", "null", "\"a\""}) {
            esperaErro(criarCom("\"100.0\"", "\"100.0\"", q), "Informe a quantidade.", "itens[0].quantidade");
        }
    }

    @Test
    void limitesValidosSaoAceitos() throws Exception {
        assertThat(status(criarCom("\"1000.0\"", "\"0.1\"", "999"))).isEqualTo(201);
        assertThat(status(criarCom("\"0.1\"", "\"1000.0\"", "1"))).isEqualTo(201);
    }

    @Test
    void medidaComDuasCasasEArredondadaParaUmaMeioParaCima() throws Exception {
        MvcResult r = criarCom("\"100.25\"", "\"100.0\"", "1");
        assertThat(status(r)).isEqualTo(201);
        JsonNode i = corpo(r).get("dados").get("itens").get(0);
        assertThat(i.get("larguraCm").asString()).isEqualTo("100.3");
        assertThat(i.get("areaM2").asString()).isEqualTo("1.0030");
    }

    @Test
    void medidaNumericaNoJsonTambemEAceita() throws Exception {
        MvcResult r = criarCom("120.5", "190", "2");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("dados").get("itens").get(0).get("larguraCm").asString()).isEqualTo("120.5");
    }

    @Test
    void erroNoSegundoItemApontaAPosicao() throws Exception {
        String ruim = "{\"tipo\":\"VIDRO\",\"materialId\":" + vidroId + ",\"larguraCm\":\"0\",\"alturaCm\":\"10.0\",\"quantidade\":1}";
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", null, umItem(), ruim));
        esperaErro(r, "Informe a largura.", "itens[1].larguraCm");
    }

    @Test
    void valorGrandeNaoEstouraAColuna() throws Exception {
        // 1000 x 1000 x 999 a R$ 380,00: área 99.900 m² e valor de R$ 37.962.000,00
        MvcResult r = criarCom("\"1000.0\"", "\"1000.0\"", "999");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("dados").get("valorItens").asString()).isEqualTo("37962000.00");
    }
}
