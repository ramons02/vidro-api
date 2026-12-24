package br.com.artevidros.business.projeto3d;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Desenha o QR Code em PNG com ZXing, correção de erro M. A mesma imagem serve à tela e ao PDF da proposta. */
@Component
public class QrCodeService {
    public static final int TAMANHO_MINIMO = 200;
    public static final int TAMANHO_MAXIMO = 800;
    public static final int TAMANHO_PADRAO = 480;

    public byte[] png(String conteudo, int tamanho) {
        if (conteudo == null || conteudo.isBlank() || tamanho < TAMANHO_MINIMO || tamanho > TAMANHO_MAXIMO) {
            throw new IllegalArgumentException("Parâmetros inválidos para o QR Code.");
        }
        try {
            BitMatrix matriz = new QRCodeWriter().encode(conteudo, BarcodeFormat.QR_CODE, tamanho, tamanho,
                    Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M, EncodeHintType.MARGIN, 2,
                            EncodeHintType.CHARACTER_SET, "UTF-8"));
            try (ByteArrayOutputStream saida = new ByteArrayOutputStream()) {
                MatrixToImageWriter.writeToStream(matriz, "PNG", saida);
                return saida.toByteArray();
            }
        } catch (com.google.zxing.WriterException | IOException e) {
            throw new IllegalStateException("Não foi possível gerar o QR Code.", e);
        }
    }
}
