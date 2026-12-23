package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.artevidros.business.propostas.assinatura.ImagemAssinaturaValidador;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** HU-14 (T001): validação da imagem da assinatura. FR-008. */
class ImagemAssinaturaValidadorTest {
    private static final String MSG = "Assinatura inválida. Desenhe novamente.";

    private static byte[] valida(byte[] png) {
        return ImagemAssinaturaValidador.validar(Base64.getEncoder().encodeToString(png));
    }

    private static void recusa(String base64) {
        assertThatThrownBy(() -> ImagemAssinaturaValidador.validar(base64)).hasMessage(MSG);
    }

    @Test
    void aceitaPngComTraco() {
        byte[] png = ImagensTeste.traco();
        assertThat(valida(png)).isEqualTo(png);
    }

    @Test
    void aceitaNoLimiteDeDimensaoEDePixels() {
        valida(ImagensTeste.traco(1200, 440));
        valida(ImagensTeste.comPixels(50));
    }

    @Test
    void recusaAcimaDoLimiteDeDimensao() {
        recusa(Base64.getEncoder().encodeToString(ImagensTeste.traco(1201, 440)));
        recusa(Base64.getEncoder().encodeToString(ImagensTeste.traco(1200, 441)));
    }

    @Test
    void recusaImagemTransparenteEComPoucosPixels() {
        recusa(Base64.getEncoder().encodeToString(ImagensTeste.transparente(600, 220)));
        recusa(Base64.getEncoder().encodeToString(ImagensTeste.comPixels(49)));
    }

    @Test
    void recusaNaoPngVazioENuloEBase64Invalido() {
        recusa(Base64.getEncoder().encodeToString(ImagensTeste.jpeg()));
        recusa(Base64.getEncoder().encodeToString("texto qualquer".getBytes()));
        recusa("");
        recusa("   ");
        recusa(null);
        recusa("isto não é base64!!");
        recusa("data:image/png;base64," + Base64.getEncoder().encodeToString(ImagensTeste.traco()));
    }

    @Test
    void recusaAcimaDe200Kb() {
        byte[] pesada = ImagensTeste.pesada();
        assertThat(pesada.length).isGreaterThan(204_800);
        recusa(Base64.getEncoder().encodeToString(pesada));
    }

    @Test
    void recusaPngTruncado() {
        byte[] png = ImagensTeste.traco();
        byte[] cortado = java.util.Arrays.copyOf(png, png.length / 2);
        recusa(Base64.getEncoder().encodeToString(cortado));
    }
}
