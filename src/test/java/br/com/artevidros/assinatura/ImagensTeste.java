package br.com.artevidros.assinatura;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;

/** Imagens PNG fictícias para os testes de assinatura. */
public final class ImagensTeste {
    private ImagensTeste() {}

    /** Traço índigo sobre fundo transparente, com muitos pixels visíveis. */
    public static byte[] traco(int largura, int altura) {
        BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(0x10, 0x00, 0x72));
        g.setStroke(new java.awt.BasicStroke(4f));
        g.drawLine(10, altura - 10, largura / 2, 10);
        g.drawLine(largura / 2, 10, largura - 10, altura - 10);
        g.dispose();
        return png(img);
    }

    public static byte[] traco() {
        return traco(600, 220);
    }

    /** Imagem inteira transparente. */
    public static byte[] transparente(int largura, int altura) {
        return png(new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB));
    }

    /** Imagem transparente com exatamente {@code pixels} pixels opacos. */
    public static byte[] comPixels(int pixels) {
        BufferedImage img = new BufferedImage(100, 100, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < pixels; i++) {
            img.setRGB(i % 100, i / 100, 0xFF100072);
        }
        return png(img);
    }

    /** Imagem ruidosa e pesada, para passar de 200 KB. */
    public static byte[] pesada() {
        BufferedImage img = new BufferedImage(1000, 400, BufferedImage.TYPE_INT_ARGB);
        java.util.Random r = new java.util.Random(7);
        for (int x = 0; x < 1000; x++) {
            for (int y = 0; y < 400; y++) {
                img.setRGB(x, y, 0xFF000000 | r.nextInt(0xFFFFFF));
            }
        }
        return png(img);
    }

    public static byte[] png(BufferedImage img) {
        try (ByteArrayOutputStream s = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", s);
            return s.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    public static byte[] jpeg() {
        BufferedImage img = new BufferedImage(200, 100, BufferedImage.TYPE_INT_RGB);
        try (ByteArrayOutputStream s = new ByteArrayOutputStream()) {
            ImageIO.write(img, "jpg", s);
            return s.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
