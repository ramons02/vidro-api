package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T010/T013): ambiente e foto na rota pública, só com foto e posição salvas. FR-007, FR-011, FR-014, SC-005. */
class PublicoAmbienteTest extends Projeto3dTesteBase {

    @Test
    void semFotoOuSemPosicaoAmbienteEhNulo() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String token = tokenVigente(id);
        assertThat(corpo(publico(token)).get("dados").get("ambiente").isNull()).isTrue();
        enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        assertThat(corpo(publico(token)).get("dados").get("ambiente").isNull()).isTrue();
        assertThat(status(fotoPublica(token))).isEqualTo(404);
    }

    @Test
    void comFotoEPosicaoTrazOAmbienteEServeAFoto() throws Exception {
        long id = orcamentoComAmbiente();
        String token = tokenVigente(id);
        var a = corpo(publico(token)).get("dados").get("ambiente");
        assertThat(a.get("indiceItem").asInt()).isZero();
        assertThat(a.get("x").decimalValue()).isEqualByComparingTo(new BigDecimal("0.5"));
        assertThat(a.get("y").decimalValue()).isEqualByComparingTo(new BigDecimal("0.4"));
        assertThat(a.get("largura").decimalValue()).isEqualByComparingTo(new BigDecimal("0.3"));
        assertThat(a.get("rotacao").decimalValue()).isEqualByComparingTo(new BigDecimal("10"));
        assertThat(a.get("giro").decimalValue()).isEqualByComparingTo(new BigDecimal("-20"));
        assertThat(a.get("larguraPx").asInt()).isEqualTo(400);
        assertThat(a.get("alturaPx").asInt()).isEqualTo(300);

        MvcResult f = fotoPublica(token);
        assertThat(status(f)).isEqualTo(200);
        assertThat(f.getResponse().getContentType()).isEqualTo("image/png");
        assertThat(ImageIO.read(new ByteArrayInputStream(f.getResponse().getContentAsByteArray())).getHeight()).isEqualTo(300);
    }

    @Test
    void indiceDoItemSegueAListaPublica() throws Exception {
        long id = orcamentoMisto();
        link(id);
        enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        long segundo = jdbc.queryForObject("SELECT id FROM orcamento_itens WHERE orcamento_id = ? AND ativo ORDER BY posicao, id OFFSET 1 LIMIT 1",
                Long.class, id);
        salvarPosicao(id, posicao(segundo, "0.5", "0.5", "0.4", "0", "0"));
        assertThat(corpo(publico(tokenVigente(id))).get("dados").get("ambiente").get("indiceItem").asInt()).isEqualTo(1);
    }

    @Test
    void itemPosicionadoRemovidoTiraOAmbienteEAFotoPublica() throws Exception {
        long id = orcamentoComAmbiente();
        String token = tokenVigente(id);
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE id = ?", primeiroItem(id));
        assertThat(corpo(publico(token)).get("dados").get("ambiente").isNull()).isTrue();
        assertThat(status(fotoPublica(token))).isEqualTo(404);
    }

    @Test
    void fotoPublicaTemOsCabecalhosEOs404SaoUniformes() throws Exception {
        long id = orcamentoComAmbiente();
        String token = tokenVigente(id);
        MvcResult ok = fotoPublica(token);
        assertThat(ok.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(ok.getResponse().getHeader("X-Robots-Tag")).isEqualTo("noindex");
        assertThat(ok.getResponse().getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(ok.getResponse().getHeaders("Set-Cookie")).isEmpty();

        String inexistente = fotoPublica("D".repeat(43)).getResponse().getContentAsString();
        MvcResult curto = fotoPublica("curto");
        assertThat(status(curto)).isEqualTo(404);
        assertThat(curto.getResponse().getContentAsString()).isEqualTo(inexistente);
        assertThat(corpo(curto).get("mensagem").asString()).isEqualTo(MSG_INVALIDO);
        assertThat(curto.getResponse().getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(curto.getResponse().getHeader("Referrer-Policy")).isEqualTo("no-referrer");

        desativar(id);
        MvcResult desativado = fotoPublica(token);
        assertThat(status(desativado)).isEqualTo(404);
        assertThat(desativado.getResponse().getContentAsString()).isEqualTo(inexistente);
    }

    @Test
    void arquivoQueSumiuTiraAOpcaoDeAmbiente() throws Exception {
        long id = orcamentoComAmbiente();
        String token = tokenVigente(id);
        String caminho = jdbc.queryForObject("SELECT caminho FROM projeto_3d_ambientes WHERE orcamento_id = ?", String.class, id);
        java.nio.file.Files.delete(DIRETORIO.resolve(caminho));
        assertThat(corpo(publico(token)).get("dados").get("ambiente").isNull()).isTrue();
        assertThat(status(fotoPublica(token))).isEqualTo(404);
    }

    @Test
    void respostaPublicaNaoTrazCaminhoNemDadosPessoais() throws Exception {
        long id = orcamentoComAmbiente();
        String bruto = publico(tokenVigente(id)).getResponse().getContentAsString();
        assertThat(bruto).doesNotContain("caminho", "projeto3d/", "Maria Fernandes", "31988221010");
        assertThat(new String(fotoPublica(tokenVigente(id)).getResponse().getContentAsByteArray(), StandardCharsets.ISO_8859_1))
                .doesNotContain("Exif");
    }
}
