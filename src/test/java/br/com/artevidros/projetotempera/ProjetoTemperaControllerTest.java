package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-16 (T014): GET do projeto para orçamento Aprovado, não Aprovado e inexistente. FR-001, CA-1 e CA-2. */
class ProjetoTemperaControllerTest extends TemperaTesteBase {

    @Test
    void aprovadoDevolveAListaComMedidasEAreaTotal() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = projetoBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Projeto para têmpera calculado.");
        JsonNode p = corpo(r).get("dados");
        List<Long> itens = itensDe(id);
        assertThat(p.get("orcamentoId").asLong()).isEqualTo(id);
        assertThat(p.get("numero").asString()).isEqualTo("#0001");
        assertThat(p.get("grupos")).hasSize(1);
        assertThat(p.get("grupos").get(0).get("fornecedor").isNull()).isTrue();

        JsonNode folha = peca(p, itens.get(0));
        assertThat(folha.get("quantidade").asInt()).isEqualTo(4);
        assertThat(folha.get("larguraCm").asString()).isEqualTo("47.0");
        assertThat(folha.get("alturaCm").asString()).isEqualTo("109.0");
        assertThat(folha.get("espessuraMm").asInt()).isEqualTo(8);
        assertThat(folha.get("tipoVidro").asString()).isEqualTo("Temperado incolor 8mm");
        assertThat(folha.get("lapidacao").asString()).isEqualTo("RETA");
        assertThat(folha.get("furosQuantidade").asInt()).isZero();
        assertThat(folha.get("areaM2").asString()).isEqualTo("2.0492");
        assertThat(folha.get("descontoVidroLarguraCm").asString()).isEqualTo("6.0");
        assertThat(folha.get("descontoVidroAlturaCm").asString()).isEqualTo("7.0");
        assertThat(folha.get("erro").isNull()).isTrue();

        JsonNode avulso = peca(p, itens.get(1));
        assertThat(avulso.get("quantidade").asInt()).isEqualTo(2);
        assertThat(avulso.get("larguraCm").asString()).isEqualTo("100.0");
        assertThat(avulso.get("alturaCm").asString()).isEqualTo("80.0");
        assertThat(avulso.get("areaM2").asString()).isEqualTo("1.6000");

        assertThat(p.get("grupos").get(0).get("areaTotalM2").asString()).isEqualTo("3.65");
        assertThat(p.get("areaTotalM2").asString()).isEqualTo("3.65");
        assertThat(p.get("itensForaDaTempera").asInt()).isEqualTo(1);
        assertThat(p.get("podeEnviar").asBoolean()).isTrue();
        assertThat(p.get("avisos")).isEmpty();
        assertThat(p.get("envios")).isEmpty();
    }

    @Test
    void naoAprovadoRecebe422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Vidros", null, itemAvulso())).get("id").asLong();
        MvcResult r = projetoBruto(rascunho);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString())
                .isEqualTo("O projeto para têmpera só é gerado para orçamento Aprovado.");
        enviar(rascunho);
        assertThat(status(projetoBruto(rascunho))).isEqualTo(422);
    }

    @Test
    void recusadoRecebe422() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Vidros", null, itemAvulso())).get("id").asLong();
        enviar(id);
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/orcamentos/" + id + "/recusar"));
        assertThat(status(projetoBruto(id))).isEqualTo(422);
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        MvcResult r = projetoBruto(987654L);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void semTokenRecebe401() throws Exception {
        assertThat(status(mvc.perform(get("/api/projeto-tempera/1")).andReturn())).isEqualTo(401);
    }
}
