package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-17 (T015): PDF com as mesmas barras e peças da tela; registro de envio só sem pendências. FR-009, FR-015 e CA-5. */
class PdfEEnvioTest extends PlanoCorteTesteBase {

    @Test
    void pdfTemAsMesmasBarrasEPecasDaTela() throws Exception {
        long id = aprovadoReferencia();
        MvcResult r = pdfPlanoBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Content-Disposition")).contains("attachment", "plano-corte-0001.pdf");
        String t = textoDoPdf(r.getResponse().getContentAsByteArray());
        assertThat(t).contains("Arte Vidros", "#0001", "Maria Fernandes", "Plano de corte", "Suprema 25");
        assertThat(t).contains("Marco Suprema 25", "Travessa Suprema 25", "Montante Suprema 25");
        assertThat(t).contains("520,6 cm", "79,4 cm", "120,0 cm", "426,1 cm", "581,2 cm", "348,6 cm", "251,4 cm");
        assertThat(t).contains("200,0 cm", "53,0 cm", "116,0 cm", "90° / 90°");
        assertThat(t).contains("19,92 m", "5 barras");
        JsonNode tela = plano(id);
        int pecasNaTela = 0;
        for (JsonNode g : tela.get("grupos")) {
            for (JsonNode b : g.get("barras")) {
                pecasNaTela += b.get("pecas").size();
                assertThat(t).contains("Uso " + b.get("usadoCm").asString().replace('.', ',') + " cm");
            }
        }
        assertThat(pecasNaTela).isEqualTo(20);
        assertThat(t).doesNotContain("31988221010");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_plano_corte", Integer.class)).isZero();
    }

    @Test
    void pdfComPecaForaDaBarraRecebe422() throws Exception {
        long id = aprovadoReferencia();
        jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = 150.0 WHERE id = 1");
        MvcResult r = pdfPlanoBruto(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Há pendências no plano de corte.");
    }

    @Test
    void pdfEmOrcamentoNaoAprovadoOuInexistente() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        assertThat(status(pdfPlanoBruto(rascunho))).isEqualTo(422);
        assertThat(status(pdfPlanoBruto(987654L))).isEqualTo(404);
    }

    @Test
    void registraEnvioComDataEUsuarioEListaNoHistorico() throws Exception {
        long id = aprovadoReferencia();
        MvcResult r = enviarPlanoBruto(id);
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Envio registrado.");
        assertThat(corpo(r).get("dados").get("enviadoEm").asString()).isNotBlank();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_plano_corte WHERE orcamento_id = ?"
                + " AND usuario_id IS NOT NULL AND enviado_em IS NOT NULL", Integer.class, id)).isEqualTo(1);
        enviarPlanoBruto(id);
        JsonNode envios = plano(id).get("envios");
        assertThat(envios).hasSize(2);
        assertThat(envios.get(0).get("id").asLong()).isGreaterThan(envios.get(1).get("id").asLong());
    }

    @Test
    void envioComPendenciaOuForaDoStatusNaoEhGravado() throws Exception {
        long id = aprovadoReferencia();
        jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = 150.0 WHERE id = 1");
        MvcResult r = enviarPlanoBruto(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Há pendências no plano de corte.");
        long rascunho = criar(corpoOrcamento(clienteId, "Janela", null, itemV1())).get("id").asLong();
        assertThat(status(enviarPlanoBruto(rascunho))).isEqualTo(422);
        assertThat(status(enviarPlanoBruto(987654L))).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_plano_corte", Integer.class)).isZero();
    }

    @Test
    void pecaForaDaBarraGeraAvisoEBloqueiaOEnvio() throws Exception {
        long id = aprovadoReferencia();
        jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = 150.0 WHERE id = 1");
        JsonNode p = plano(id);
        assertThat(p.get("podeEnviar").asBoolean()).isFalse();
        assertThat(p.get("pecasForaDaBarra")).hasSize(2);
        assertThat(p.get("pecasForaDaBarra").get(0).get("medidaCm").asString()).isEqualTo("200.0");
        assertThat(p.get("avisos").get(0).asString()).isEqualTo("Peça de 200,0 cm maior que a barra de 150,0 cm.");
        assertThat(p.get("avisos")).hasSize(1);
        assertThat(grupo(p, "Marco Suprema 25", "Branco").get("barras")).hasSize(2);
    }
}
