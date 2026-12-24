package br.com.artevidros.core.pdf;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** Layout comum dos PDFs: marca d'água em todas as páginas, cabeçalho com os dados, rodapé e texto extraível. */
class LayoutPdfTest {
    private static byte[] pdf(EmpresaPdf empresa, int paginas) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
            for (int i = 0; i < paginas; i++) {
                PDPage pagina = LayoutPdf.novaPagina(doc);
                try (PDPageContentStream cs = LayoutPdf.abrir(doc, pagina)) {
                    if (i == 0) {
                        LayoutPdf.cabecalho(doc, cs, empresa, 50f, "Proposta 0042", "Emitida em 24/12/2026");
                    }
                    cs.beginText();
                    cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                    cs.newLineAtOffset(50, 500);
                    cs.showText("Corpo da pagina " + (i + 1));
                    cs.endText();
                }
            }
            LayoutPdf.rodapes(doc, empresa, 50f, "Proposta 0042");
            doc.save(saida);
            return saida.toByteArray();
        }
    }

    private static String texto(byte[] pdf) throws IOException {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(d);
        }
    }

    @Test
    void marcaDaguaEstaEmTodasAsPaginasComNoveCentoDeOpacidadeEAntesDoConteudo() throws Exception {
        try (PDDocument d = Loader.loadPDF(pdf(EmpresaPdf.padrao(), 3))) {
            assertThat(d.getNumberOfPages()).isEqualTo(3);
            for (PDPage p : d.getPages()) {
                boolean opacidade = false;
                for (COSName nome : p.getResources().getExtGStateNames()) {
                    PDExtendedGraphicsState gs = p.getResources().getExtGState(nome);
                    opacidade |= gs.getStrokingAlphaConstant() != null
                            && Math.abs(gs.getStrokingAlphaConstant() - LayoutPdf.OPACIDADE_MARCA) < 0.001f;
                }
                assertThat(opacidade).as("opacidade da marca d'água").isTrue();
                String conteudo = new String(p.getContents().readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
                int marca = conteudo.indexOf(" gs");
                int primeiroTexto = conteudo.indexOf("BT");
                assertThat(marca).isPositive();
                assertThat(p.getResources().getXObjectNames()).as("imagem da marca d'água").isNotEmpty();
                assertThat(marca).as("marca antes do texto").isLessThan(primeiroTexto);
            }
        }
    }

    @Test
    void cabecalhoTrazNomeSloganEContatoEOTextoContinuaExtraivel() throws Exception {
        EmpresaPdf e = new EmpresaPdf("Vidros do Zé", "00.000.000/0001-00", "(11) 91234-5678", "ze@vidros.com.br");
        String t = texto(pdf(e, 2)).replaceAll("\\s+", " ");
        assertThat(t).contains("Vidros do Zé", LayoutPdf.SLOGAN,
                "CNPJ 00.000.000/0001-00 | (11) 91234-5678 | ze@vidros.com.br", "Proposta 0042",
                "Emitida em 24/12/2026", "Corpo da pagina 1", "Corpo da pagina 2", "Proposta 0042 - página 1 de 2",
                "Proposta 0042 - página 2 de 2", "Vidros do Zé | " + LayoutPdf.SLOGAN);
    }

    @Test
    void campoAusenteEOmitidoENuncaSaiNull() throws Exception {
        String t = texto(pdf(new EmpresaPdf("Arte Vidros", null, "  ", "contato@arte.com"), 1));
        assertThat(t).doesNotContain("null").doesNotContain("CNPJ").contains("contato@arte.com");
        String vazio = texto(pdf(new EmpresaPdf(null, null, null, null), 1));
        assertThat(vazio).doesNotContain("null").contains("Arte Vidros");
    }

    @Test
    void linhaDeContatoSoComOQueExiste() {
        assertThat(new EmpresaPdf("A", null, "123", null).linhaContato()).isEqualTo("123");
        assertThat(new EmpresaPdf("A", "CNPJ 1", null, "a@b").linhaContato()).isEqualTo("CNPJ 1 | a@b");
        assertThat(new EmpresaPdf("A", null, null, null).linhaContato()).isEmpty();
        assertThat(new EmpresaPdf("null", "null", null, null).nome()).isEqualTo("Arte Vidros");
    }
}
