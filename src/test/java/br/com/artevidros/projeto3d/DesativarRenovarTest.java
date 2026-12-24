package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T015): desativar e renovar o link. FR-011, SC-006. */
class DesativarRenovarTest extends Projeto3dTesteBase {

    @Test
    void desativarInvalidaOTokenAntigoEEIdempotente() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String token = tokenVigente(id);
        MvcResult d = desativar(id);
        assertThat(status(d)).isEqualTo(200);
        assertThat(corpo(d).get("mensagem").asString()).isEqualTo("Link 3D desativado.");
        for (int i = 0; i < 3; i++) {
            assertThat(status(publico(token))).isEqualTo(404);
        }
        assertThat(status(desativar(id))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE orcamento_id = ? AND NOT ativo AND revogado_em IS NOT NULL",
                Integer.class, id)).isEqualTo(1);
    }

    @Test
    void desativarSemLinkResponde200() throws Exception {
        long id = orcamentoMisto();
        assertThat(status(desativar(id))).isEqualTo(200);
    }

    @Test
    void renovarCriaNovoTokenEOAntigoContinuaInvalido() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String antigo = tokenVigente(id);
        desativar(id);
        MvcResult r = renovar(id);
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Novo link 3D criado.");
        String novo = tokenVigente(id);
        assertThat(novo).isNotEqualTo(antigo);
        assertThat(corpo(r).get("dados").get("url").asString()).isEqualTo(urlEsperada(novo));
        assertThat(status(publico(antigo))).isEqualTo(404);
        assertThat(status(publico(novo))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE orcamento_id = ? AND ativo", Integer.class, id))
                .isEqualTo(1);
    }

    @Test
    void renovarComLinkVigenteDesativaOAntigoNaMesmaOperacao() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String antigo = tokenVigente(id);
        assertThat(status(renovar(id))).isEqualTo(201);
        assertThat(status(publico(antigo))).isEqualTo(404);
        assertThat(status(publico(tokenVigente(id)))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(2);
    }

    @Test
    void renovarSemLinkPrevioCria() throws Exception {
        long id = orcamentoMisto();
        assertThat(status(renovar(id))).isEqualTo(201);
        assertThat(status(publico(tokenVigente(id)))).isEqualTo(200);
    }
}
