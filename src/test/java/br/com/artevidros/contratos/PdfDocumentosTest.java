package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.time.LocalDate;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-27 (T021): PDFs de contrato e recibo. FR-008, FR-017, CA-3, SC-004 e SC-006. */
class PdfDocumentosTest extends DocumentosTesteBase {

    private static boolean temImagem(byte[] pdf) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            for (PDPage p : d.getPages()) {
                for (COSName n : p.getResources().getXObjectNames()) {
                    if (p.getResources().isImageXObject(n)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void semEmoji(String t) {
        assertThat(t.codePoints().noneMatch(cp -> cp >= 0x1F000 || (cp >= 0x2600 && cp <= 0x27BF))).isTrue();
    }

    @Test
    void pdfDoContratoTemLogoCamposEAssinaturas() throws Exception {
        int arquivosAntes = jdbc.queryForObject("SELECT count(*) FROM propostas_pdf", Integer.class);
        long id = gerarContrato(",\"contratanteComplemento\":\"CPF 000.000.000-00\"").get("id").asLong();
        MvcResult r = pdfContratoBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(r.getResponse().getHeader("Content-Disposition")).contains("attachment")
                .contains("contrato-orcamento-");
        byte[] pdf = r.getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
        String t = textoDoPdf(pdf);
        assertThat(t).contains("Arte Vidros", "Maria Fernandes", "CPF 000.000.000-00", "R$ 4.600,00", "R$ 2.300,00",
                "Objeto: Box de banheiro", "Contratada", "Contratante", "Assinatura da contratada",
                "Assinatura do contratante", LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")))
                .doesNotContain("{{");
        semEmoji(t);
        assertThat(temImagem(pdf)).isTrue();
        // o PDF não é guardado: nenhuma tabela de arquivo foi usada
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf", Integer.class)).isEqualTo(arquivosAntes);
    }

    @Test
    void pdfDoReciboTemNumeroClienteValorEReferencia() throws Exception {
        long id = recibo("2300.00").get("id").asLong();
        int numero = jdbc.queryForObject("SELECT numero FROM recibos WHERE id = ?", Integer.class, id);
        MvcResult r = pdfReciboBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(r.getResponse().getHeader("Content-Disposition")).contains(String.format("recibo-%04d.pdf", numero));
        byte[] pdf = r.getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4, java.nio.charset.StandardCharsets.ISO_8859_1)).isEqualTo("%PDF");
        String t = textoDoPdf(pdf).replaceAll("\\s+", " ");
        assertThat(t).contains("Arte Vidros", "Recibo nº " + numero, "Recebi de Maria Fernandes", "R$ 2.300,00",
                "referente a Entrada", "do orçamento nº").doesNotContain("{{");
        semEmoji(t);
        assertThat(temImagem(pdf)).isTrue();
    }

    @Test
    void reciboCanceladoNaoGeraPdf() throws Exception {
        long id = recibo("100.00").get("id").asLong();
        alternarReciboBruto(id);
        MvcResult r = pdfReciboBruto(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Recibo cancelado não gera PDF.");
    }

    @Test
    void nomeMuitoLongoQuebraLinhaSemCortar() throws Exception {
        String longo = "Nome Muito Comprido ".repeat(12).trim();
        jdbc.update("UPDATE clientes SET nome = ?, nome_cif = NULL WHERE id = ?", longo.substring(0, 120), clienteId);
        long id = gerarContrato("").get("id").asLong();
        String t = textoDoPdf(pdfContratoBruto(id).getResponse().getContentAsByteArray()).replaceAll("\\s+", " ");
        assertThat(t).contains("Nome Muito Comprido Nome Muito Comprido");
    }

    @Test
    void pdfInexistenteRecebe404() throws Exception {
        assertThat(status(pdfContratoBruto(999999L))).isEqualTo(404);
        assertThat(status(pdfReciboBruto(999999L))).isEqualTo(404);
    }
}
