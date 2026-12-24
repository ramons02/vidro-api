package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;

/** HU-28 (T016): QR Code "Veja em 3D" no PDF da proposta. FR-011, FR-012, CA-4, SC-005. */
class PropostaPdfQrCodeTest extends Projeto3dTesteBase {
    private byte[] pdf(long id) throws Exception {
        var r = pdfBruto(id);
        assertThat(status(r)).isEqualTo(200);
        return r.getResponse().getContentAsByteArray();
    }

    @Test
    void pdfTemAChamadaEOQrCodeDoLinkVigente() throws Exception {
        long id = orcamentoMisto();
        link(id);
        byte[] pdf = pdf(id);
        assertThat(textoDoPdf(pdf)).contains("Veja em 3D");
        assertThat(qrCodesDoPdf(pdf)).containsExactly(urlEsperada(tokenVigente(id)));
    }

    @Test
    void qrCodeDoPdfEDaTelaSaoOMesmoEndereco() throws Exception {
        long id = orcamentoMisto();
        byte[] tela = qrcode(id, null).getResponse().getContentAsByteArray();
        assertThat(qrCodesDoPdf(pdf(id))).containsExactly(decodificarPng(tela));
    }

    @Test
    void semLinkPrevioOPdfCriaOLinkEInclui() throws Exception {
        long id = orcamentoMisto();
        assertThat(qrCodesDoPdf(pdf(id))).containsExactly(urlEsperada(tokenVigente(id)));
    }

    @Test
    void linkDesativadoGeraPdfSemQrCodeENaoRecria() throws Exception {
        long id = orcamentoMisto();
        link(id);
        desativar(id);
        byte[] pdf = pdf(id);
        assertThat(textoDoPdf(pdf)).doesNotContain("Veja em 3D");
        assertThat(qrCodesDoPdf(pdf)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE ativo", Integer.class)).isZero();
    }

    @Test
    void pdfGravadoNoEnvioTrazOQrCodeDoLink() throws Exception {
        long id = orcamentoMisto();
        assertThat(status(enviarBruto(id))).isEqualTo(200);
        byte[] gravado = Files.readAllBytes(arquivoDoPdf(id));
        assertThat(qrCodesDoPdf(gravado)).containsExactly(urlEsperada(tokenVigente(id)));
        assertThat(textoDoPdf(gravado)).contains("Veja em 3D");
    }
}
