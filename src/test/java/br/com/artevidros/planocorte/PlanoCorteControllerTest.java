package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-17 (T013): GET do plano para Aprovado, não Aprovado, sem esquadria e inexistente. FR-001, CA-1 a CA-4. */
class PlanoCorteControllerTest extends PlanoCorteTesteBase {

    @Test
    void aprovadoDevolveOPlanoDeReferencia() throws Exception {
        long id = aprovadoReferencia();
        MvcResult r = planoBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Plano de corte calculado.");
        JsonNode p = corpo(r).get("dados");
        assertThat(p.get("orcamentoId").asLong()).isEqualTo(id);
        assertThat(p.get("numero").asString()).isEqualTo("#0001");
        assertThat(p.get("cliente").asString()).isEqualTo("Maria Fernandes");
        assertThat(p.get("comprimentoBarraCm").asString()).isEqualTo("600.0");
        assertThat(p.get("perdaSerraCm").asString()).isEqualTo("0.3");
        assertThat(p.get("totalPerfilMetros").asString()).isEqualTo("19.92");
        assertThat(p.get("totalBarras").asInt()).isEqualTo(5);
        assertThat(p.get("podeEnviar").asBoolean()).isTrue();
        assertThat(p.get("avisos")).isEmpty();
        assertThat(p.get("pecasForaDaBarra")).isEmpty();
        assertThat(p.get("envios")).isEmpty();
        assertThat(p.get("linhasUsadas")).hasSize(1);
        assertThat(p.get("linhasUsadas").get(0).get("linha").asString()).isEqualTo("Suprema 25");
        assertThat(p.get("linhasUsadas").get(0).get("trespasseCm").asString()).isEqualTo("3.0");
        assertThat(p.get("linhasUsadas").get(0).get("descontoAlturaCm").asString()).isEqualTo("4.0");

        assertThat(p.get("grupos")).hasSize(3);
        JsonNode marco = grupo(p, "Marco Suprema 25", "Branco");
        assertThat(marco.get("totalPecas").asInt()).isEqualTo(4);
        assertThat(marco.get("totalMetros").asString()).isEqualTo("6.40");
        assertThat(marco.get("barras")).hasSize(2);
        assertThat(marco.get("barras").get(0).get("usadoCm").asString()).isEqualTo("520.6");
        assertThat(marco.get("barras").get(0).get("sobraCm").asString()).isEqualTo("79.4");
        assertThat(marco.get("barras").get(0).get("pecas")).hasSize(3);
        assertThat(marco.get("barras").get(1).get("usadoCm").asString()).isEqualTo("120.0");
        JsonNode travessa = grupo(p, "Travessa Suprema 25", "Branco");
        assertThat(travessa.get("totalMetros").asString()).isEqualTo("4.24");
        assertThat(travessa.get("barras").get(0).get("usadoCm").asString()).isEqualTo("426.1");
        JsonNode montante = grupo(p, "Montante Suprema 25", "Branco");
        assertThat(montante.get("totalMetros").asString()).isEqualTo("9.28");
        assertThat(montante.get("barras").get(0).get("usadoCm").asString()).isEqualTo("581.2");
        assertThat(montante.get("barras").get(1).get("usadoCm").asString()).isEqualTo("348.6");
        JsonNode peca = marco.get("barras").get(0).get("pecas").get(0);
        assertThat(peca.get("itemId").asLong()).isEqualTo(itensDe(id).get(0));
        assertThat(peca.get("peca").asString()).isEqualTo("Marco superior/inferior");
        assertThat(peca.get("medidaCm").asString()).isEqualTo("200.0");
    }

    @Test
    void naoAprovadoRecebe422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        MvcResult r = planoBruto(rascunho);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O plano de corte só é gerado para orçamento Aprovado.");
        long enviado = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        enviar(enviado);
        assertThat(status(planoBruto(enviado))).isEqualTo(422);
    }

    @Test
    void semEsquadriaRecebe422() throws Exception {
        long id = aprovado(item(vidroId, "100.0", "80.0", 2));
        MvcResult r = planoBruto(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Este orçamento não tem esquadria de alumínio.");
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        MvcResult r = planoBruto(987654L);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void vidroAvulsoNoMesmoOrcamentoNaoEntraNoPlano() throws Exception {
        long id = aprovado(itemV1(), item(vidroId, "100.0", "80.0", 2));
        JsonNode p = plano(id);
        assertThat(p.get("totalBarras").asInt()).isEqualTo(5);
        assertThat(p.get("totalPerfilMetros").asString()).isEqualTo("19.92");
    }
}
