package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import br.com.artevidros.business.propostas.PropostaPdfGerador;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** HU-13 (T005): aviso de Rascunho no PDF. FR-002. */
class PdfRascunhoTest {
    private final PropostaPdfGerador gerador = new PropostaPdfGerador();

    private String texto(StatusOrcamento status) throws Exception {
        try (PDDocument d = Loader.loadPDF(gerador.gerar(ExemplosProposta.exemplo(status)))) {
            return new PDFTextStripper().getText(d);
        }
    }

    @Test
    void rascunhoTemOAvisoEAValidadeAPartirDoEnvio() throws Exception {
        String t = texto(StatusOrcamento.RASCUNHO);
        assertThat(t).contains("Rascunho: valores sujeitos a alteração");
        assertThat(t).contains("válida por 15 dias a partir do envio");
    }

    @Test
    void enviadoAprovadoERecusadoNaoTemOAviso() throws Exception {
        for (StatusOrcamento s : new StatusOrcamento[] {StatusOrcamento.ENVIADO, StatusOrcamento.APROVADO, StatusOrcamento.RECUSADO}) {
            assertThat(texto(s)).as(s.name()).doesNotContain("Rascunho");
        }
    }
}
