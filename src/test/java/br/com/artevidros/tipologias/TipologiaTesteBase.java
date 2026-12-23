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
        jdbc.update("DELETE FROM linhas_aluminio");
    }

    /** Insere uma linha de alumínio direto no banco e devolve o id. */
    protected long inserirLinha(String nome, boolean ativa) {
        return jdbc.queryForObject("INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm, desconto_altura_cm,"
                + " ativo) VALUES (?, 38, 3.0, 4.0, ?) RETURNING id", Long.class, nome, ativa);
    }

    protected static String aspas(String valor) {
        return valor == null ? "null" : "\"" + valor + "\"";
    }

    /** Monta o corpo do cadastro; campos nulos vão como null. */
    protected static String corpo(String nome, String categoria, Integer folhas, String modelo, Long linha,
            String trespasse, String desconto, Boolean meia) {
        return "{\"nome\":" + aspas(nome) + ",\"categoria\":" + aspas(categoria) + ",\"folhas\":" + folhas
                + ",\"modelo\":" + aspas(modelo) + ",\"linhaAluminioId\":" + linha + ",\"trespasseCm\":"
                + aspas(trespasse) + ",\"descontoAlturaCm\":" + aspas(desconto) + ",\"meiaEsquadria\":" + meia + "}";
    }

    protected org.springframework.test.web.servlet.MvcResult cadastrar(String corpo) throws Exception {
        return chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/tipologias"),
                corpo);
    }

    /** Insere uma tipologia própria de vidro direto no banco e devolve o id. */
    protected long inserirPropriaVidro(String nome) {
        return jdbc.queryForObject("INSERT INTO tipologias (nome, categoria, folhas, modelo, propria)"
                + " VALUES (?, 'VIDRO_TEMPERADO', 2, 'PORTA', true) RETURNING id", Long.class, nome);
    }
}
