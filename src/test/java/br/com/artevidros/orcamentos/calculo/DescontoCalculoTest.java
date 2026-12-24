package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.CalculoOrcamento;
import br.com.artevidros.business.orcamentos.calculo.CalculoOrcamento.ItemCalculado;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** HU-30 (T003): total com desconto e limites; os mesmos vetores valem no app (SC-002, FR-006, FR-007). */
class DescontoCalculoTest {

    @Test
    void todosOsVetoresDeDescontoBatem() throws Exception {
        try (InputStream in = DescontoCalculoTest.class.getResourceAsStream("/calculo/vetores-desconto.json")) {
            assertThat(in).isNotNull();
            JsonNode casos = new ObjectMapper().readTree(in).get("total");
            assertThat(casos.size()).isGreaterThanOrEqualTo(7);
            for (JsonNode v : casos) {
                String caso = v.get("caso").asString();
                BigDecimal itens = new BigDecimal(v.get("valorItens").asString());
                BigDecimal instalacao = new BigDecimal(v.get("instalacao").asString());
                BigDecimal desconto = new BigDecimal(v.get("desconto").asString());
                boolean valido = CalculoOrcamento.descontoValido(desconto, itens, instalacao);
                assertThat(valido).as(caso + " valido").isEqualTo(v.get("valido").asBoolean());
                if (valido) {
                    BigDecimal total = CalculoOrcamento.total(itens, instalacao, desconto);
                    assertThat(total).as(caso + " total").isEqualTo(new BigDecimal(v.get("total").asString()));
                    assertThat(total.scale()).as(caso + " escala").isEqualTo(2);
                }
            }
        }
    }

    @Test
    void calcularDescontaDoTotalSemMexerEmItensEInstalacao() {
        var r = CalculoOrcamento.calcular(List.of(new ItemCalculado(new BigDecimal("1.0000"), new BigDecimal("1000.00"))),
                new BigDecimal("10.00"), new BigDecimal("100.00"));
        assertThat(r.valorItens()).isEqualTo(new BigDecimal("1000.00"));
        assertThat(r.valorInstalacao()).isEqualTo(new BigDecimal("100.00"));
        assertThat(r.valorTotal()).isEqualTo(new BigDecimal("1000.00"));
    }

    @Test
    void semDescontoOTotalNaoMuda() {
        var itens = List.of(new ItemCalculado(new BigDecimal("1.0000"), new BigDecimal("1000.00")));
        assertThat(CalculoOrcamento.calcular(itens, new BigDecimal("10.00")).valorTotal())
                .isEqualTo(CalculoOrcamento.calcular(itens, new BigDecimal("10.00"), new BigDecimal("0.00")).valorTotal());
    }
}
