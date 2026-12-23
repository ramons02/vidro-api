package br.com.artevidros.business.propostas.assinatura;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

/** Código de verificação impresso no PDF: 16 caracteres hexadecimais em 4 grupos (HU-14, D5). */
public final class CodigoVerificacao {
    private CodigoVerificacao() {}

    public static String calcular(String documentoHash, String imagemSha256, Instant assinadoEm) {
        try {
            byte[] entrada = (documentoHash + imagemSha256 + assinadoEm).getBytes(StandardCharsets.UTF_8);
            String hex = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(entrada))
                    .substring(0, 16).toUpperCase();
            return formatar(hex);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Os 16 caracteres gravados em 4 grupos de 4. */
    public static String formatar(String bruto) {
        return bruto.substring(0, 4) + "-" + bruto.substring(4, 8) + "-" + bruto.substring(8, 12) + "-" + bruto.substring(12, 16);
    }
}
