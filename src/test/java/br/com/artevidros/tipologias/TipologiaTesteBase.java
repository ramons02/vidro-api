package br.com.artevidros.tipologias;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/** Base dos testes de tipologias: a biblioteca inicial fica intacta e as próprias são removidas a cada teste. */
abstract class TipologiaTesteBase extends AdminIntegracaoBase {

    @BeforeEach
    void limparPropriasAntes() {
        jdbc.update("DELETE FROM tipologias WHERE propria");
    }

    @AfterEach
    void limparPropriasDepois() {
        jdbc.update("DELETE FROM tipologias WHERE propria");
    }

    /** Insere uma tipologia própria de vidro direto no banco e devolve o id. */
    protected long inserirPropriaVidro(String nome) {
        return jdbc.queryForObject("INSERT INTO tipologias (nome, categoria, folhas, modelo, propria)"
                + " VALUES (?, 'VIDRO_TEMPERADO', 2, 'PORTA', true) RETURNING id", Long.class, nome);
    }
}
