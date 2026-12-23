package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-09 (T007): regras de negócio do cadastro (422). FR-010, FR-014 e SC-005. */
class TipologiaRegrasTest extends TipologiaTesteBase {

    private static String vidro(String nome) {
        return corpo(nome, "VIDRO_COMUM", 1, "VIDRO_FIXO", null, null, null, null);
    }

    @Test
    void linhaInexistenteOuInativa() throws Exception {
        long inativa = inserirLinha("Linha Inativa", false);
        for (long id : new long[] {999999L, inativa}) {
            MvcResult r = cadastrar(corpo("X", "ALUMINIO", 2, "JANELA", id, null, null, true));
            assertThat(status(r)).isEqualTo(422);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Escolha uma linha de alumínio ativa.");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE propria", Integer.class)).isZero();
    }

    @Test
    void nomeRepetidoSemDiferenciarCaixaNemEspacos() throws Exception {
        assertThat(status(cadastrar(vidro("Janela Unica")))).isEqualTo(201);
        MvcResult r = cadastrar(vidro("  janela unica "));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Já existe uma tipologia com esse nome.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tipologias WHERE propria", Integer.class)).isEqualTo(1);
    }

    @Test
    void nomeRepetidoContraABiblioteca() throws Exception {
        MvcResult r = cadastrar(vidro("BOX DE CANTO"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Já existe uma tipologia com esse nome.");
    }

    @Test
    void nomeDeTipologiaExcluidaFicaLivre() throws Exception {
        long id = corpo(cadastrar(vidro("Reaproveitada"))).get("dados").get("id").asLong();
        assertThat(status(cadastrar(vidro("Reaproveitada")))).isEqualTo(422);
        assertThat(status(chamar(delete("/api/tipologias/" + id)))).isEqualTo(200);
        assertThat(status(cadastrar(vidro("Reaproveitada")))).isEqualTo(201);
    }
}
