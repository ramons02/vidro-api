package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-28 (T010): rota pública com token válido, sem autenticação. FR-004, FR-005, CA-2. */
class PublicoProjeto3dTest extends Projeto3dTesteBase {

    @Test
    void semLoginDevolveOsItensComOsCamposDoContrato() throws Exception {
        long id = orcamentoMisto();
        link(id);
        MvcResult r = publico(tokenVigente(id));
        assertThat(status(r)).isEqualTo(200);
        JsonNode corpo = corpo(r);
        assertThat(corpo.get("sucesso").asBoolean()).isTrue();
        assertThat(corpo.get("mensagem").asString()).isEqualTo("Projeto 3D.");
        JsonNode dados = corpo.get("dados");
        assertThat(dados.get("empresa").asString()).isEqualTo("Arte Vidros");
        assertThat(dados.get("itens")).hasSize(2);

        JsonNode vidro = dados.get("itens").get(0);
        assertThat(vidro.get("tipo").asString()).isEqualTo("VIDRO");
        assertThat(vidro.get("rotulo").asString()).isEqualTo("Vidro Temperado incolor 8mm");
        assertThat(vidro.get("folhas").isNull()).isTrue();
        assertThat(vidro.get("corPerfil").isNull()).isTrue();
        assertThat(vidro.get("vidro").asString()).isEqualTo("Temperado incolor 8mm");
        assertThat(vidro.get("larguraCm").decimalValue()).isEqualByComparingTo(new BigDecimal("120.0"));
        assertThat(vidro.get("alturaCm").decimalValue()).isEqualByComparingTo(new BigDecimal("190.0"));
        assertThat(vidro.get("quantidade").asInt()).isEqualTo(1);
        assertThat(vidro.get("modelo").isNull()).isTrue();
        assertThat(vidro.get("categoria").isNull()).isTrue();

        JsonNode janela = dados.get("itens").get(1);
        assertThat(janela.get("tipo").asString()).isEqualTo("ESQUADRIA");
        assertThat(janela.get("rotulo").asString()).isEqualTo("Janela 4 folhas");
        assertThat(janela.get("folhas").asInt()).isEqualTo(4);
        assertThat(janela.get("corPerfil").asString()).isEqualTo("Branco");
        assertThat(janela.get("vidro").asString()).isEqualTo("Temperado incolor 8mm");
        assertThat(janela.get("larguraCm").decimalValue()).isEqualByComparingTo(new BigDecimal("200.0"));
        assertThat(janela.get("alturaCm").decimalValue()).isEqualByComparingTo(new BigDecimal("120.0"));
        // HU-33: modelo e categoria da tipologia, para a maquete; nenhum outro campo novo.
        assertThat(janela.get("modelo").asString()).isEqualTo("JANELA");
        assertThat(janela.get("categoria").asString()).isEqualTo("ALUMINIO");
        assertThat(janela.propertyNames()).containsExactlyInAnyOrder("tipo", "rotulo", "folhas", "corPerfil", "vidro",
                "larguraCm", "alturaCm", "quantidade", "modelo", "categoria", "modeloPeca", "corFerragem");
    }

    @Test
    void orcamentoSemItensVoltaListaVazia() throws Exception {
        long id = orcamentoMisto();
        link(id);
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE orcamento_id = ?", id);
        MvcResult r = publico(tokenVigente(id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("itens")).isEmpty();
    }
}
