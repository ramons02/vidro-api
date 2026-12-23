package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.CalculoOrcamento;
import br.com.artevidros.business.orcamentos.calculo.CalculoOrcamento.ItemCalculado;
import br.com.artevidros.business.orcamentos.calculo.ResultadoOrcamento;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** HU-11 (T004): área total, itens, instalação percentual e total, com os vetores compartilhados. FR-004, FR-007, FR-010. */
class CalculoOrcamentoTest {

    private static List<JsonNode> vetores() throws Exception {
        try (InputStream in = CalculoOrcamentoTest.class.getResourceAsStream("/calculo/vetores-calculo.json")) {
            assertThat(in).isNotNull();
            List<JsonNode> casos = new ArrayList<>();
            new ObjectMapper().readTree(in).get("orcamento").forEach(casos::add);
            return casos;
        }
    }

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    @Test
    void todosOsVetoresDoOrcamentoBatem() throws Exception {
        List<JsonNode> casos = vetores();
        assertThat(casos).hasSizeGreaterThanOrEqualTo(7);
        for (JsonNode v : casos) {
            String caso = v.get("caso").asString();
            List<ItemCalculado> itens = new ArrayList<>();
            v.get("itens").forEach(i -> itens.add(new ItemCalculado(d(i.get("area").asString()), d(i.get("valor").asString()))));
            ResultadoOrcamento r = CalculoOrcamento.calcular(itens, d(v.get("percentual").asString()));
            assertThat(r.areaTotal()).as(caso + " area").isEqualTo(d(v.get("areaTotal").asString()));
            assertThat(r.areaTotalExibicao()).as(caso + " area exibida").isEqualTo(d(v.get("areaTotalExibicao").asString()));
            assertThat(r.valorItens()).as(caso + " itens").isEqualTo(d(v.get("valorItens").asString()));
            assertThat(r.valorInstalacao()).as(caso + " instalacao").isEqualTo(d(v.get("instalacao").asString()));
            assertThat(r.valorTotal()).as(caso + " total").isEqualTo(d(v.get("total").asString()));
            assertThat(r.valorTotal().scale()).as(caso + " escala").isEqualTo(2);
        }
    }

    @Test
    void instalacaoUsaMeioParaCimaENaoBancario() {
        // 10,30 x 15% = 1,545 vira 1,55 (o arredondamento bancário daria 1,54)
        assertThat(CalculoOrcamento.instalacao(d("10.30"), d("15.00"))).isEqualTo(d("1.55"));
        assertThat(CalculoOrcamento.instalacao(d("434.69"), d("10.00"))).isEqualTo(d("43.47"));
    }

    @Test
    void totalEASomaDosValoresJaArredondados() {
        ResultadoOrcamento r = CalculoOrcamento.calcular(
                List.of(new ItemCalculado(d("1.0000"), d("0.01")), new ItemCalculado(d("1.0000"), d("0.01"))), d("15.00"));
        assertThat(r.valorTotal()).isEqualTo(r.valorItens().add(r.valorInstalacao()));
    }

    @Test
    void semItensTudoZero() {
        ResultadoOrcamento r = CalculoOrcamento.calcular(List.of(), d("15.00"));
        assertThat(r.valorTotal()).isEqualTo(d("0.00"));
        assertThat(r.areaTotal()).isEqualTo(d("0.0000"));
    }

    @Test
    void percentualZeroECem() {
        assertThat(CalculoOrcamento.instalacao(d("866.40"), d("0.00"))).isEqualTo(d("0.00"));
        assertThat(CalculoOrcamento.instalacao(d("866.40"), d("100.00"))).isEqualTo(d("866.40"));
    }
}
