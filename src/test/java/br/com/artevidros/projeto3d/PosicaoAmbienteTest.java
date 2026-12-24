package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-28 (T010): posição da peça sobre a foto. FR-010. */
class PosicaoAmbienteTest extends Projeto3dTesteBase {

    @Test
    void salvaAPosicaoERefleteNoEstado() throws Exception {
        long id = orcamentoMisto();
        enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        long item = primeiroItem(id);
        MvcResult r = salvarPosicao(id, posicao(item, "0.5", "0.4", "0.3", "10.5", "-20"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Posição salva.");
        var p = corpo(estado(id)).get("dados").get("posicao");
        assertThat(p.get("itemId").asLong()).isEqualTo(item);
        assertThat(p.get("x").decimalValue()).isEqualByComparingTo(new BigDecimal("0.5"));
        assertThat(p.get("y").decimalValue()).isEqualByComparingTo(new BigDecimal("0.4"));
        assertThat(p.get("largura").decimalValue()).isEqualByComparingTo(new BigDecimal("0.3"));
        assertThat(p.get("rotacao").decimalValue()).isEqualByComparingTo(new BigDecimal("10.5"));
        assertThat(p.get("giro").decimalValue()).isEqualByComparingTo(new BigDecimal("-20"));
    }

    @Test
    void arredondaParaAEscalaDoBancoComHalfUp() throws Exception {
        long id = orcamentoMisto();
        enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        assertThat(status(salvarPosicao(id, posicao(primeiroItem(id), "0.123455", "0.1", "0.2", "1.25", "0")))).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT pos_x FROM projeto_3d_ambientes WHERE orcamento_id = ?", BigDecimal.class, id))
                .isEqualByComparingTo(new BigDecimal("0.12346"));
        assertThat(jdbc.queryForObject("SELECT rotacao_graus FROM projeto_3d_ambientes WHERE orcamento_id = ?", BigDecimal.class, id))
                .isEqualByComparingTo(new BigDecimal("1.3"));
    }

    @Test
    void regravarSubstituiAPosicao() throws Exception {
        long id = orcamentoComAmbiente();
        assertThat(status(salvarPosicao(id, posicao(primeiroItem(id), "0.1", "0.2", "0.9", "0", "0")))).isEqualTo(200);
        assertThat(corpo(estado(id)).get("dados").get("posicao").get("x").decimalValue()).isEqualByComparingTo(new BigDecimal("0.1"));
    }

    @Test
    void semFotoRecebe422() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = salvarPosicao(id, posicao(primeiroItem(id), "0.5", "0.5", "0.2", "0", "0"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Anexe a foto do local antes de posicionar a peça.");
    }

    @Test
    void itemDeOutroOrcamentoOuInativoRecebe422() throws Exception {
        long id = orcamentoMisto();
        long outro = orcamentoMisto();
        enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        assertThat(status(salvarPosicao(id, posicao(primeiroItem(outro), "0.5", "0.5", "0.2", "0", "0")))).isEqualTo(422);
        assertThat(status(salvarPosicao(id, posicao(999999, "0.5", "0.5", "0.2", "0", "0")))).isEqualTo(422);
        long item = primeiroItem(id);
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE id = ?", item);
        assertThat(status(salvarPosicao(id, posicao(item, "0.5", "0.5", "0.2", "0", "0")))).isEqualTo(422);
    }

    @Test
    void valoresForaDosLimitesRecebem400() throws Exception {
        long id = orcamentoMisto();
        enviarFoto(id, imagem("png", 400, 300), "casa.png", "image/png");
        long i = primeiroItem(id);
        for (String ruim : new String[] {posicao(i, "1.1", "0.5", "0.2", "0", "0"), posicao(i, "-0.1", "0.5", "0.2", "0", "0"),
                posicao(i, "0.5", "1.5", "0.2", "0", "0"), posicao(i, "0.5", "0.5", "0", "0", "0"),
                posicao(i, "0.5", "0.5", "1.1", "0", "0"), posicao(i, "0.5", "0.5", "0.2", "46", "0"),
                posicao(i, "0.5", "0.5", "0.2", "0", "-61"), "{\"itemId\":" + i + "}", "{}"}) {
            MvcResult r = salvarPosicao(id, ruim);
            assertThat(status(r)).as(ruim).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Posição inválida.");
        }
        assertThat(status(salvarPosicao(id, posicao(i, "0", "1", "1", "-45", "60")))).isEqualTo(200);
    }

    @Test
    void itemRemovidoDoOrcamentoSomeComAPosicao() throws Exception {
        long id = orcamentoComAmbiente();
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE id = ?", primeiroItem(id));
        var estado = corpo(estado(id)).get("dados");
        assertThat(estado.get("posicao").isNull()).isTrue();
        assertThat(estado.get("foto").isNull()).isFalse();
    }
}
