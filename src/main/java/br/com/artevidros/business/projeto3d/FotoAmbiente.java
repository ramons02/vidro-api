package br.com.artevidros.business.projeto3d;

import br.com.artevidros.core.exceptions.HttpException;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.http.HttpStatus;

/**
 * Valida a foto pelo conteúdo (JPG ou PNG, até 2 MB e 1600 px) e a regrava sem metadados (EXIF, localização, texto).
 * O tipo declarado pelo cliente e o nome do arquivo não valem.
 */
final class FotoAmbiente {
    static final String MSG_INVALIDA = "Envie uma foto JPG ou PNG de até 2 MB.";
    static final int MAX_BYTES = 2 * 1024 * 1024;
    static final int MAX_LADO_PX = 1600;

    record Regravada(byte[] bytes, String extensao, String tipo, int larguraPx, int alturaPx) {}

    private FotoAmbiente() {}

    static Regravada regravar(byte[] original) {
        if (original == null || original.length == 0 || original.length > MAX_BYTES) {
            throw invalida();
        }
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(original))) {
            Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
            if (!leitores.hasNext()) {
                throw invalida();
            }
            ImageReader leitor = leitores.next();
            try {
                String formato = leitor.getFormatName().toLowerCase();
                boolean jpeg = formato.equals("jpeg") || formato.equals("jpg");
                if (!jpeg && !formato.equals("png")) {
                    throw invalida();
                }
                leitor.setInput(entrada, true, true);
                int largura = leitor.getWidth(0);
                int altura = leitor.getHeight(0);
                if (largura < 1 || altura < 1 || largura > MAX_LADO_PX || altura > MAX_LADO_PX) {
                    throw invalida();
                }
                BufferedImage imagem = leitor.read(0);
                return jpeg ? comoJpeg(imagem) : comoPng(imagem);
            } finally {
                leitor.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof HttpException h) {
                throw h;
            }
            throw invalida();
        }
    }

    private static Regravada comoPng(BufferedImage imagem) throws IOException {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        if (!ImageIO.write(imagem, "png", saida)) {
            throw invalida();
        }
        return new Regravada(saida.toByteArray(), "png", "image/png", imagem.getWidth(), imagem.getHeight());
    }

    private static Regravada comoJpeg(BufferedImage imagem) throws IOException {
        BufferedImage rgb = new BufferedImage(imagem.getWidth(), imagem.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        g.drawImage(imagem, 0, 0, java.awt.Color.WHITE, null);
        g.dispose();
        ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam param = escritor.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.9f);
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            try (MemoryCacheImageOutputStream fluxo = new MemoryCacheImageOutputStream(saida)) {
                escritor.setOutput(fluxo);
                escritor.write(null, new IIOImage(rgb, null, null), param);
            }
            return new Regravada(saida.toByteArray(), "jpg", "image/jpeg", rgb.getWidth(), rgb.getHeight());
        } finally {
            escritor.dispose();
        }
    }

    private static HttpException invalida() {
        return new HttpException(HttpStatus.BAD_REQUEST, MSG_INVALIDA);
    }
}
