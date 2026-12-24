package br.com.artevidros.core.pdf;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** HU-32 (T029, FR-022): o documento com dado pessoal traz o aviso curto de privacidade em todas as páginas. */
class AvisoPrivacidadePdfTest {
    private static String texto(byte[] pdf) throws Exception {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(d);
        }
    }

    @Test
    void documentoComAvisoTrazOTextoEDocumentoSemAvisoNao() throws Exception {
        byte[] com = new DocumentoPdf(EmpresaPdf.padrao(), "Contrato 1").cabecalho("Contrato", "x").paragrafo("Cláusula.")
                .avisoPrivacidade().gerar();
        byte[] sem = new DocumentoPdf(EmpresaPdf.padrao(), "Contrato 1").cabecalho("Contrato", "x").paragrafo("Cláusula.").gerar();
        assertThat(texto(com)).contains("LGPD").contains("direitos de titular");
        assertThat(texto(sem)).doesNotContain("LGPD");
    }
}
