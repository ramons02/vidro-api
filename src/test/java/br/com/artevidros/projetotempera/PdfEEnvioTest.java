package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-16 (T017): PDF com todas as peças e a mesma área da tela; registro de envio por canal. FR-009, FR-014, CA-3, SC-004. */
class PdfEEnvioTest extends TemperaTesteBase {

    @Test
    void pdfTemTodasAsPecasEAMesmaAreaDaTela() throws Exception {
        long id = aprovadoPadrao();
        long item = itensDe(id).get(1);
        salvarItemBruto(id, item, "{\"lapidacao\":\"POLIDA\",\"furosQuantidade\":2,\"furoDiametroMm\":\"12.0\","
                + "\"observacao\":\"Furos a 10 cm da borda\"}");
        MvcResult r = pdfTemperaBruto(id, "null");
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Content-Disposition")).contains("attachment", "tempera-0001.pdf");
        String t = textoDoPdf(r.getResponse().getContentAsByteArray());
        assertThat(t).contains("Arte Vidros", "#0001", "Maria Fernandes", "Sem fornecedor");
        assertThat(t).contains("47,0", "109,0", "100,0", "80,0", "Temperado incolor 8mm");
        assertThat(t).contains("Reta", "Polida", "2 de 12,0 mm", "Furos a 10 cm da borda");
        assertThat(t).contains("3,65 m²");
        JsonNode tela = projeto(id);
        assertThat(tela.get("grupos").get(0).get("areaTotalM2").asString()).isEqualTo("3.65");
        assertThat(t).doesNotContain("31988221010");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_tempera", Integer.class)).isZero();
    }

    @Test
    void pdfDeFornecedorSoLevaOSeuGrupo() throws Exception {
        garantirFornecedores();
        long bh = fornecedor("Vidros BH Têmpera", "(31) 90000-0000");
        long vidro10 = cadastrarMaterial("Temperado verde 10mm", "VIDRO", "M2", "450.00");
        jdbc.update("UPDATE materiais SET temperado = true, espessura_mm = 10 WHERE id = ?", vidro10);
        vincular(vidro10, bh);
        long id = aprovado(itemAvulso(), item(vidro10, "70.0", "60.0", 1));
        MvcResult r = pdfTemperaBruto(id, String.valueOf(bh));
        assertThat(status(r)).isEqualTo(200);
        String t = textoDoPdf(r.getResponse().getContentAsByteArray());
        assertThat(t).contains("Vidros BH Têmpera", "70,0", "60,0", "0,42 m²");
        assertThat(t).doesNotContain("100,0");
    }

    @Test
    void fornecedorSemPecasRecebe422() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = pdfTemperaBruto(id, "999");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Não há peças para este fornecedor.");
    }

    @Test
    void pdfEmOrcamentoNaoAprovadoRecebe422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Vidros", null, itemAvulso())).get("id").asLong();
        assertThat(status(pdfTemperaBruto(rascunho, "null"))).isEqualTo(422);
        assertThat(status(pdfTemperaBruto(987654L, "null"))).isEqualTo(404);
    }

    @Test
    void registraEnvioPdfComDataEUsuarioEListaNoHistorico() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = enviarTemperaBruto(id, "null", "PDF");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Envio registrado.");
        assertThat(corpo(r).get("dados").get("canal").asString()).isEqualTo("PDF");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_tempera WHERE orcamento_id = ? AND usuario_id IS NOT NULL"
                + " AND fornecedor_id IS NULL AND canal = 'PDF'", Integer.class, id)).isEqualTo(1);
        JsonNode envios = projeto(id).get("envios");
        assertThat(envios).hasSize(1);
        assertThat(envios.get(0).get("canal").asString()).isEqualTo("PDF");
        assertThat(envios.get(0).get("fornecedor").asString()).isEqualTo("Sem fornecedor");
        assertThat(envios.get(0).get("enviadoEm").asString()).isNotBlank();
    }

    @Test
    void whatsappExigeFornecedorComWhatsapp() throws Exception {
        garantirFornecedores();
        long sem = fornecedor("Sem Zap", null);
        long com = fornecedor("Com Zap", "(31) 90000-0000");
        vincular(vidroId, com);
        long id = aprovado(itemAvulso());
        MvcResult nulo = enviarTemperaBruto(id, "null", "WHATSAPP");
        assertThat(status(nulo)).isEqualTo(422);
        assertThat(corpo(nulo).get("mensagem").asString()).isEqualTo("O fornecedor não tem WhatsApp cadastrado.");
        jdbc.update("UPDATE fornecedores SET whatsapp = NULL, whatsapp_cif = NULL WHERE id = ?", com);
        assertThat(status(enviarTemperaBruto(id, String.valueOf(com), "WHATSAPP"))).isEqualTo(422);
        assertThat(status(enviarTemperaBruto(id, String.valueOf(sem), "WHATSAPP"))).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM envios_tempera", Integer.class)).isZero();
        jdbc.update("UPDATE fornecedores SET whatsapp = '31900000000', whatsapp_cif = NULL WHERE id = ?", com);
        assertThat(status(enviarTemperaBruto(id, String.valueOf(com), "WHATSAPP"))).isEqualTo(201);
        assertThat(projeto(id).get("envios").get(0).get("fornecedor").asString()).isEqualTo("Com Zap");
    }

    @Test
    void canalInvalidoRecebe400() throws Exception {
        long id = aprovadoPadrao();
        MvcResult r = enviarTemperaBruto(id, "null", "EMAIL");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Canal inválido.");
    }

    @Test
    void envioEmOrcamentoNaoAprovadoRecebe422() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Vidros", null, itemAvulso())).get("id").asLong();
        assertThat(status(enviarTemperaBruto(rascunho, "null", "PDF"))).isEqualTo(422);
    }
}
