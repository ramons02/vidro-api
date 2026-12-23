package br.com.artevidros.business.propostas.assinatura;

import br.com.artevidros.core.exceptions.HttpException;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.http.HttpStatus;

/** Valida a imagem da assinatura: PNG, até 200 KB, até 1200 x 440 e ao menos 50 pixels visíveis (HU-14, FR-008). */
public final class ImagemAssinaturaValidador {
    public static final String MSG_INVALIDA = "Assinatura inválida. Desenhe novamente.";
    static final int LIMITE_BYTES = 204_800;
    static final int LARGURA_MAXIMA = 1200;
    static final int ALTURA_MAXIMA = 440;
    static final int PIXELS_MINIMOS = 50;
    private static final byte[] ASSINATURA_PNG = {(byte) 0x89, 'P', 'N', 'G'};

    private ImagemAssinaturaValidador() {}

    /** Devolve os bytes do PNG; lança 400 com a mensagem padrão para qualquer imagem recusada. */
    public static byte[] validar(String base64) {
        byte[] bytes = decodificar(base64);
        if (bytes.length == 0 || bytes.length > LIMITE_BYTES || !comecaComoPng(bytes)) {
            throw invalida();
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReadersByFormatName("png");
            if (in == null || !leitores.hasNext()) {
                throw invalida();
            }
            ImageReader leitor = leitores.next();
            try {
                leitor.setInput(in);
                if (leitor.getWidth(0) > LARGURA_MAXIMA || leitor.getHeight(0) > ALTURA_MAXIMA) {
                    throw invalida();
                }
                BufferedImage img = leitor.read(0);
                if (pixelsVisiveis(img) < PIXELS_MINIMOS) {
                    throw invalida();
                }
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof HttpException h) {
                throw h;
            }
            throw invalida();
        }
        return bytes;
    }

    private static byte[] decodificar(String base64) {
        if (base64 == null || base64.isBlank() || base64.length() > LIMITE_BYTES * 4 / 3 + 8) {
            throw invalida();
        }
        try {
            return Base64.getDecoder().decode(base64.trim());
        } catch (IllegalArgumentException e) {
            throw invalida();
        }
    }

    private static boolean comecaComoPng(byte[] b) {
        if (b.length < ASSINATURA_PNG.length) {
            return false;
        }
        for (int i = 0; i < ASSINATURA_PNG.length; i++) {
            if (b[i] != ASSINATURA_PNG[i]) {
                return false;
            }
        }
        return true;
    }

    private static int pixelsVisiveis(BufferedImage img) {
        int total = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((img.getRGB(x, y) >>> 24) != 0) {
                    total++;
                }
            }
        }
        return total;
    }

    private static HttpException invalida() {
        return new HttpException(HttpStatus.BAD_REQUEST, MSG_INVALIDA);
    }
}
