package br.com.artevidros.core.pdf;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** HU-35 (FR-001 a FR-006): bloco curto de privacidade ao fim dos documentos entregues ao cliente. */
class AvisoPrivacidadePdfTest {
    private static final EmpresaPdf COMPLETA = new EmpresaPdf("Vidraçaria Exemplo Ltda", "11222333000181",
            "(31) 3333-4444", "contato@exemplo.com.br", "privacidade@exemplo.com.br", "https://app.exemplo.com.br/");

    private static String texto(byte[] pdf) throws Exception {
        try (PDDocument d = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(d).replaceAll("\\s+", " ");
        }
    }

    private static byte[] documento(EmpresaPdf e, boolean aviso) throws Exception {
        DocumentoPdf d = new DocumentoPdf(e, "Contrato 1");
        if (aviso) {
            d.avisoPrivacidade();
        }
        return d.cabecalho("Contrato", "x").paragrafo("Cláusula.").gerar();
    }

    @Test
    void documentoComAvisoTrazOBlocoEDocumentoSemAvisoNao() throws Exception {
        String com = texto(documento(COMPLETA, true));
        assertThat(com).contains("PRIVACIDADE (LGPD)", "Controlador: Vidraçaria Exemplo Ltda", "CNPJ 11222333000181",
                AvisoPrivacidadePdf.FINALIDADE.substring(0, 40), "pelo prazo exigido pela legislação fiscal e contratual",
                "privacidade@exemplo.com.br", "Aviso de privacidade completo em https://app.exemplo.com.br/privacidade");
        assertThat(texto(documento(COMPLETA, false))).doesNotContain("PRIVACIDADE (LGPD)");
    }

    @Test
    void semContatoDePrivacidadeUsaTelefoneEEmailDaVidracaria() {
        EmpresaPdf e = new EmpresaPdf("V", null, "(31) 3333-4444", "contato@exemplo.com.br", null, null);
        assertThat(e.contatoParaPrivacidade()).isEqualTo("(31) 3333-4444 ou contato@exemplo.com.br");
        assertThat(new EmpresaPdf("V", null, null, "a@b.com", " ", null).contatoParaPrivacidade()).isEqualTo("a@b.com");
    }

    @Test
    void semNenhumContatoOmiteSoEssaLinha() throws Exception {
        EmpresaPdf e = new EmpresaPdf("Vidraçaria Exemplo", null, null, null, null, "https://app.exemplo.com.br");
        AvisoPrivacidadePdf aviso = new AvisoPrivacidadePdf(e);
        assertThat(aviso.paragrafos()).hasSize(3).noneMatch(p -> p.contains("Direitos do titular"));
        String t = texto(documento(e, true));
        assertThat(t).contains("Controlador: Vidraçaria Exemplo.", "https://app.exemplo.com.br/privacidade")
                .doesNotContain("Direitos do titular", "null");
    }

    @Test
    void semEnderecoDoSiteOmiteSoALinhaDoAviso() {
        assertThat(new AvisoPrivacidadePdf(EmpresaPdf.padrao()).paragrafos()).hasSize(2)
                .noneMatch(p -> p.contains("completo"));
        assertThat(new AvisoPrivacidadePdf(COMPLETA).paragrafos()).hasSize(3);
    }
}
