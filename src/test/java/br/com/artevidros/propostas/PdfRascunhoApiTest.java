package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-13: PDF de Rascunho gerado na hora, com aviso e sem gravar arquivo. FR-002, D5. */
class PdfRascunhoApiTest extends PropostaTesteBase {

    @Test
    void rascunhoGeraNaHoraComAvisoESemGravar() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = pdfBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        String t = textoDoPdf(r.getResponse().getContentAsByteArray());
        assertThat(t).contains("Rascunho: valores sujeitos a alteração", "R$ 2.915,66", "válida por 15 dias a partir do envio");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("RASCUNHO");
        assertThat(jdbc.queryForObject("SELECT congelado_em IS NULL FROM orcamentos WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        assertThat(status(pdfBruto(999999L))).isEqualTo(404);
    }
}
