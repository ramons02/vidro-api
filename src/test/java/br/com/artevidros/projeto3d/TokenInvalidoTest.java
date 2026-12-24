package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T012): todo token que não vale recebe o mesmo 404. FR-010, SC-006. */
class TokenInvalidoTest extends Projeto3dTesteBase {

    private void uniforme(MvcResult r) throws Exception {
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_INVALIDO);
        assertThat(corpo(r).get("sucesso").asBoolean()).isFalse();
        assertThat(corpo(r).get("dados").isNull()).isTrue();
    }

    @Test
    void inexistenteEFormatoInvalidoRecebem404() throws Exception {
        uniforme(publico("A".repeat(43)));
        uniforme(publico("curto"));
        uniforme(publico("A".repeat(44)));
        uniforme(publico("A".repeat(42) + "!"));
    }

    @Test
    void desativadoEOrcamentoInativoRecebem404() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String token = tokenVigente(id);
        jdbc.update("UPDATE orcamentos SET ativo = false WHERE id = ?", id);
        uniforme(publico(token));
        jdbc.update("UPDATE orcamentos SET ativo = true WHERE id = ?", id);
        assertThat(status(publico(token))).isEqualTo(200);
        desativar(id);
        uniforme(publico(token));
    }

    @Test
    void todosOsCorposSaoIdenticos() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String token = tokenVigente(id);
        String inexistente = publico("B".repeat(43)).getResponse().getContentAsString();
        String formato = publico("curto").getResponse().getContentAsString();
        desativar(id);
        String desativado = publico(token).getResponse().getContentAsString();
        assertThat(formato).isEqualTo(inexistente);
        assertThat(desativado).isEqualTo(inexistente);
    }
}
