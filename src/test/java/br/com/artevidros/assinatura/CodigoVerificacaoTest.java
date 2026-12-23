package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.assinatura.CodigoVerificacao;
import java.time.Instant;
import org.junit.jupiter.api.Test;

/** HU-14 (T002): código de verificação em 4 grupos de 4, determinístico. FR-004. */
class CodigoVerificacaoTest {
    private static final String DOC = "a".repeat(64);
    private static final String IMG = "b".repeat(64);
    private static final Instant T = Instant.parse("2026-12-23T13:20:00Z");

    @Test
    void formatoEmQuatroGruposDeQuatroHexMaiusculos() {
        String c = CodigoVerificacao.calcular(DOC, IMG, T);
        assertThat(c).matches("[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}-[0-9A-F]{4}");
    }

    @Test
    void ehDeterministico() {
        assertThat(CodigoVerificacao.calcular(DOC, IMG, T)).isEqualTo(CodigoVerificacao.calcular(DOC, IMG, T));
    }

    @Test
    void vetorConhecido() throws Exception {
        String bruto = java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                .digest((DOC + IMG + "2026-12-23T13:20:00Z").getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .substring(0, 16).toUpperCase();
        String esperado = bruto.substring(0, 4) + "-" + bruto.substring(4, 8) + "-" + bruto.substring(8, 12) + "-"
                + bruto.substring(12, 16);
        assertThat(CodigoVerificacao.calcular(DOC, IMG, T)).isEqualTo(esperado);
    }

    @Test
    void mudaComQualquerEntrada() {
        String base = CodigoVerificacao.calcular(DOC, IMG, T);
        assertThat(CodigoVerificacao.calcular("c".repeat(64), IMG, T)).isNotEqualTo(base);
        assertThat(CodigoVerificacao.calcular(DOC, "c".repeat(64), T)).isNotEqualTo(base);
        assertThat(CodigoVerificacao.calcular(DOC, IMG, T.plusSeconds(1))).isNotEqualTo(base);
    }
}
