package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.projeto3d.TokenGerador;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** HU-28 (T007): token de 256 bits em 43 caracteres seguros para URL. FR-002, SC-002. */
class TokenGeradorTest {
    private final TokenGerador gerador = new TokenGerador();

    @Test
    void dezMilTokensDistintosCom43CaracteresSegurosParaUrl() {
        Set<String> vistos = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            String t = gerador.gerar();
            assertThat(t).hasSize(43).matches("[A-Za-z0-9_-]{43}");
            vistos.add(t);
        }
        assertThat(vistos).hasSize(10_000);
    }

    @Test
    void decodificaPara32Bytes() {
        assertThat(java.util.Base64.getUrlDecoder().decode(gerador.gerar())).hasSize(32);
    }
}
