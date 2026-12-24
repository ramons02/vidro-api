package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T008): obter ou criar o link, um vigente por orçamento, sem recriar sozinho depois de desativar. FR-002. */
class ObterOuCriarLinkTest extends Projeto3dTesteBase {

    @Test
    void primeiraChamadaCriaEASegundaDevolveOMesmo() throws Exception {
        long id = orcamentoMisto();
        MvcResult a = link(id);
        assertThat(status(a)).isEqualTo(201);
        assertThat(corpo(a).get("mensagem").asString()).isEqualTo("Link 3D criado.");
        String url = corpo(a).get("dados").get("url").asString();
        assertThat(url).isEqualTo(urlEsperada(tokenVigente(id)));
        assertThat(corpo(a).get("dados").get("orcamentoId").asLong()).isEqualTo(id);
        assertThat(corpo(a).get("dados").get("vigente").asBoolean()).isTrue();

        MvcResult b = link(id);
        assertThat(status(b)).isEqualTo(200);
        assertThat(corpo(b).get("mensagem").asString()).isEqualTo("Link 3D disponível.");
        assertThat(corpo(b).get("dados").get("url").asString()).isEqualTo(url);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void tokenNaoTemRelacaoComOOrcamentoEFicaComTamanhoDe43() throws Exception {
        long id = orcamentoMisto();
        link(id);
        assertThat(tokenVigente(id)).hasSize(43).matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void estadoNaoTemEfeitoColateral() throws Exception {
        long id = orcamentoMisto();
        MvcResult vazio = estado(id);
        assertThat(status(vazio)).isEqualTo(200);
        assertThat(corpo(vazio).get("dados").get("estado").asString()).isEqualTo("NAO_CRIADO");
        assertThat(corpo(vazio).get("dados").get("url").isNull()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links", Integer.class)).isZero();

        link(id);
        MvcResult vigente = estado(id);
        assertThat(corpo(vigente).get("dados").get("estado").asString()).isEqualTo("VIGENTE");
        assertThat(corpo(vigente).get("dados").get("url").asString()).isEqualTo(urlEsperada(tokenVigente(id)));
    }

    @Test
    void depoisDeDesativarNaoRecriaSozinhoEResponde422() throws Exception {
        long id = orcamentoMisto();
        link(id);
        desativar(id);
        MvcResult r = link(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O link 3D está desativado. Gere um novo link.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE ativo", Integer.class)).isZero();
        assertThat(corpo(estado(id)).get("dados").get("estado").asString()).isEqualTo("DESATIVADO");
        assertThat(status(qrcode(id, null))).isEqualTo(422);
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        assertThat(status(estado(999999))).isEqualTo(404);
        assertThat(corpo(estado(999999)).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
        assertThat(status(link(999999))).isEqualTo(404);
        assertThat(status(qrcode(999999, null))).isEqualTo(404);
        assertThat(status(desativar(999999))).isEqualTo(404);
        assertThat(status(renovar(999999))).isEqualTo(404);
    }
}
