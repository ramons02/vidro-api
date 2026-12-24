package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** HU-28 (T014): a página lê o orçamento a cada abertura. FR-019. */
class EstadoAtualTest extends Projeto3dTesteBase {

    @Test
    void alterarAsMedidasMudaARespostaSeguinte() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String token = tokenVigente(id);
        assertThat(corpo(publico(token)).get("dados").get("itens").get(0).get("larguraCm").decimalValue())
                .isEqualByComparingTo(new BigDecimal("120.0"));

        String novo = corpoOrcamento(clienteId, "Box de banheiro", null, item(vidroId, "150.0", "100.0", 2));
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(novo, 1)))).isEqualTo(200);

        var itens = corpo(publico(token)).get("dados").get("itens");
        assertThat(itens).hasSize(1);
        assertThat(itens.get(0).get("larguraCm").decimalValue()).isEqualByComparingTo(new BigDecimal("150.0"));
        assertThat(itens.get(0).get("alturaCm").decimalValue()).isEqualByComparingTo(new BigDecimal("100.0"));
        assertThat(itens.get(0).get("quantidade").asInt()).isEqualTo(2);
    }
}
