package br.com.artevidros.business.projeto3d;

import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

/** Gera o token do link 3D: 32 bytes aleatórios (256 bits) em Base64 seguro para URL, sem preenchimento (43 caracteres). */
@Component
public class TokenGerador {
    private static final int BYTES = 32;
    private final SecureRandom aleatorio = new SecureRandom();

    public String gerar() {
        byte[] bytes = new byte[BYTES];
        aleatorio.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
