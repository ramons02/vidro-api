package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.projeto3d.QrCodeService;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** HU-28 (T009): o PNG decodificado é o endereço pedido, de 200 a 800 px. FR-001, FR-003, SC-005. */
class QrCodeServiceTest {
    private static final String URL = "https://app.exemplo.com.br/3d/Xk3abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMN";
    private final QrCodeService servico = new QrCodeService();

    @Test
    void pngDecodificadoEIgualAoEndereco() throws Exception {
        byte[] png = servico.png(URL, 480);
        assertThat(Projeto3dTesteBase.decodificarPng(png)).isEqualTo(URL);
    }

    @Test
    void tamanhoDaImagemSegueOPedidoNosLimites() throws Exception {
        for (int lado : new int[] {200, 480, 800}) {
            var img = ImageIO.read(new ByteArrayInputStream(servico.png(URL, lado)));
            assertThat(img.getWidth()).isEqualTo(lado);
            assertThat(img.getHeight()).isEqualTo(lado);
        }
    }

    @Test
    void tamanhoForaDaFaixaECondicaoInvalida() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> servico.png(URL, 199));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> servico.png(URL, 801));
    }
}
