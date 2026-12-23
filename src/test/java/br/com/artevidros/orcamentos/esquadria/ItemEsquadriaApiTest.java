package br.com.artevidros.orcamentos.esquadria;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-12 (T012): item ESQUADRIA no POST. FR-001, FR-012, FR-013, FR-011, CA-1. */
class ItemEsquadriaApiTest extends EsquadriaTesteBase {

    private void esperaErro(MvcResult r, int status, String mensagem) throws Exception {
        assertThat(status(r)).isEqualTo(status);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
    }

    @Test
    void criaOItemDeEsquadriaComOVetorV1() throws Exception {
        MvcResult r = criarBruto(corpoV1());
        assertThat(status(r)).isEqualTo(201);
        JsonNode o = corpo(r).get("dados");
        JsonNode i = o.get("itens").get(0);
        assertThat(i.get("tipo").asString()).isEqualTo("ESQUADRIA");
        assertThat(i.get("valorVidro").asString()).isEqualTo("912.00");
        assertThat(i.get("valorItem").asString()).isEqualTo("1668.96");
        JsonNode e = i.get("esquadria");
        assertThat(e.get("tipologiaNome").asString()).isEqualTo("Janela 4 folhas");
        assertThat(e.get("linhaNome").asString()).isEqualTo("Suprema 25");
        assertThat(e.get("corNome").asString()).isEqualTo("Branco");
        assertThat(e.get("numFolhas").asInt()).isEqualTo(4);
        assertThat(e.get("marcoMeiaEsquadria").asBoolean()).isTrue();
        assertThat(e.get("precoMetro").asString()).isEqualTo("38.00");
        assertThat(e.get("trespasseCm").asString()).isEqualTo("3.0");
        assertThat(e.get("descontoAlturaCm").asString()).isEqualTo("4.0");
        assertThat(e.get("perfilTotalM").asString()).isEqualTo("19.920");
        assertThat(e.get("valorPerfil").asString()).isEqualTo("756.96");
        JsonNode cortes = e.get("cortes");
        assertThat(cortes).hasSize(4);
        assertThat(cortes.get(0).get("peca").asString()).isEqualTo("Marco superior/inferior");
        assertThat(cortes.get(0).get("quantidade").asInt()).isEqualTo(2);
        assertThat(cortes.get(0).get("medidaCm").asString()).isEqualTo("200.0");
        assertThat(cortes.get(0).get("anguloGraus").asInt()).isEqualTo(45);
        assertThat(cortes.get(2).get("medidaCm").asString()).isEqualTo("53.0");
        assertThat(cortes.get(3).get("medidaCm").asString()).isEqualTo("116.0");
        assertThat(o.get("valorItens").asString()).isEqualTo("1668.96");
        assertThat(o.get("valorInstalacao").asString()).isEqualTo("250.34");
        assertThat(o.get("valorTotal").asString()).isEqualTo("1919.30");
        assertThat(o.get("areaTotalM2").asString()).isEqualTo("2.4000");
    }

    @Test
    void itemDeVidroNaoTemBlocoDeEsquadria() throws Exception {
        JsonNode i = criar(corpoPadrao()).get("itens").get(0);
        assertThat(i.get("esquadria").isNull()).isTrue();
        assertThat(i.get("valorVidro").asString()).isEqualTo("866.40");
    }

    @Test
    void vidroEEsquadriaNoMesmoOrcamentoSomam() throws Exception {
        JsonNode o = criar(corpoOrcamento(clienteId, "Mista", null, umItem(), itemV1()));
        assertThat(o.get("valorItens").asString()).isEqualTo("2535.36");
    }

    @Test
    void semOBlocoEsquadriaRecebe400() throws Exception {
        String sem = "{\"tipo\":\"ESQUADRIA\",\"materialId\":" + vidroId + ",\"larguraCm\":\"200.0\",\"alturaCm\":\"120.0\",\"quantidade\":1}";
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "x", null, sem));
        esperaErro(r, 400, "Informe a tipologia, a linha e a cor.");
        assertThat(corpo(r).get("erros").get(0).get("campo").asString()).isEqualTo("itens[0].esquadria");
        String incompleto = "{\"tipo\":\"ESQUADRIA\",\"materialId\":" + vidroId
                + ",\"larguraCm\":\"200.0\",\"alturaCm\":\"120.0\",\"quantidade\":1,\"esquadria\":{\"tipologiaId\":" + janela4 + "}}";
        esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null, incompleto)), 400, "Informe a tipologia, a linha e a cor.");
    }

    @Test
    void tipoDesconhecidoRecebe400() throws Exception {
        String ruim = umItem().replace("\"VIDRO\"", "\"PORTA\"");
        esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null, ruim)), 400, "Tipo de item inválido.");
    }

    @Test
    void tipologiaInvalidaRecebe422() throws Exception {
        String msg = "Tipologia inválida. Escolha uma tipologia de alumínio.";
        long box = jdbc.queryForObject("SELECT id FROM tipologias WHERE categoria = 'VIDRO_TEMPERADO' LIMIT 1", Long.class);
        long propriaInativa = inserirPropriaAluminio("Minha janela", 2, suprema, "3.0", "4.0", true);
        jdbc.update("UPDATE tipologias SET ativo = false WHERE id = ?", propriaInativa);
        for (long t : new long[] {box, propriaInativa, 999999L}) {
            esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null,
                    itemEsquadria(vidroId, "200.0", "120.0", 1, t, suprema, corBranco))), 422, msg);
        }
    }

    @Test
    void linhaInvalidaRecebe422() throws Exception {
        jdbc.update("UPDATE linhas_aluminio SET ativo = false WHERE id = ?", gold);
        for (long l : new long[] {gold, 999999L}) {
            esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null,
                    itemEsquadria(vidroId, "200.0", "120.0", 1, janela4, l, corBranco))), 422, "Linha inativa. Escolha outra linha.");
        }
    }

    @Test
    void corInvalidaRecebe422() throws Exception {
        long preto = jdbc.queryForObject("SELECT id FROM cores_aluminio WHERE nome = 'Preto'", Long.class);
        jdbc.update("UPDATE cores_aluminio SET ativo = false WHERE id = ?", preto);
        for (long c : new long[] {preto, 999999L}) {
            esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null,
                    itemEsquadria(vidroId, "200.0", "120.0", 1, janela4, suprema, c))), 422, "Cor inválida.");
        }
    }

    @Test
    void alturaNaoMaiorQueODescontoRecebe422ComOValorDaLinha() throws Exception {
        esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null, itemEsquadria(vidroId, "100.0", "4.0", 1, janela4, suprema, corBranco))),
                422, "A altura deve ser maior que o desconto da linha (4 cm).");
        esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null, itemEsquadria(vidroId, "100.0", "4.5", 1, janela4, gold, corBranco))),
                422, "A altura deve ser maior que o desconto da linha (4,5 cm).");
    }

    @Test
    void vidroDaEsquadriaPrecisaSerVidroAtivo() throws Exception {
        long ferragem = cadastrarMaterial("Roldana", "FERRAGEM", "UN", "25.00");
        esperaErro(criarBruto(corpoOrcamento(clienteId, "x", null,
                itemEsquadria(ferragem, "200.0", "120.0", 1, janela4, suprema, corBranco))), 422,
                "Material inativo. Escolha outro tipo de vidro.");
    }
}
