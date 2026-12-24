package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T009): rota do QR Code do administrador. FR-001, FR-003, SC-005. */
class QrCodeRotaTest extends Projeto3dTesteBase {

    @Test
    void devolvePngComOEnderecoDoLinkECriaOLinkNaPrimeiraVez() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = qrcode(id, null);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("image/png");
        assertThat(r.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        byte[] png = r.getResponse().getContentAsByteArray();
        assertThat(decodificarPng(png)).isEqualTo(urlEsperada(tokenVigente(id)));
        assertThat(ImageIO.read(new ByteArrayInputStream(png)).getWidth()).isEqualTo(480);
    }

    @Test
    void respeitaOTamanhoPedido() throws Exception {
        long id = orcamentoMisto();
        byte[] png = qrcode(id, "300").getResponse().getContentAsByteArray();
        assertThat(ImageIO.read(new ByteArrayInputStream(png)).getWidth()).isEqualTo(300);
    }

    @Test
    void tamanhoForaDaFaixaRecebe400() throws Exception {
        long id = orcamentoMisto();
        for (String t : new String[] {"199", "801", "abc"}) {
            MvcResult r = qrcode(id, t);
            assertThat(status(r)).as(t).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(t.equals("abc") ? "Requisição inválida" : "Tamanho inválido.");
        }
    }
}
