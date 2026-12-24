package br.com.artevidros.core.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Canário da chave de proteção (LGPD, FR-011). Na primeira subida grava um texto cifrado em {@code lgpd_controle}; nas
 * seguintes decifra e compara. Com chave errada a API não sobe, em vez de gravar dado que a chave certa não leria. O
 * texto do canário pode vir do ambiente ({@code ARTE_VIDROS_CANARIO}); sem ele usa um texto interno.
 */
@Component
@Order(0)
public class VerificadorChave implements ApplicationRunner {
    static final String MENSAGEM = "A chave de proteção dos dados não confere.";
    private static final String TEXTO_INTERNO = "arte-vidros|canario|v1";

    private final CifradorCampo cifrador;
    private final JdbcTemplate jdbc;
    private final String texto;

    public VerificadorChave(CifradorCampo cifrador, JdbcTemplate jdbc,
            @Value("${arte-vidros.canario:}") String textoDoAmbiente) {
        this.cifrador = cifrador;
        this.jdbc = jdbc;
        this.texto = textoDoAmbiente == null || textoDoAmbiente.isBlank() ? TEXTO_INTERNO : textoDoAmbiente;
    }

    @Override
    public void run(ApplicationArguments args) {
        verificar();
    }

    /** Grava o canário na primeira vez; depois confere. Lança {@link IllegalStateException} se a chave não confere. */
    public void verificar() {
        String gravado = jdbc.queryForObject("SELECT canario FROM lgpd_controle WHERE unico", String.class);
        if (gravado == null) {
            jdbc.update("UPDATE lgpd_controle SET canario = ? WHERE unico AND canario IS NULL", cifrador.cifrar(texto));
            return;
        }
        String lido;
        try {
            lido = cifrador.decifrar(gravado);
        } catch (IllegalStateException e) {
            throw new IllegalStateException(MENSAGEM);
        }
        if (!texto.equals(lido)) {
            throw new IllegalStateException(MENSAGEM);
        }
    }
}
