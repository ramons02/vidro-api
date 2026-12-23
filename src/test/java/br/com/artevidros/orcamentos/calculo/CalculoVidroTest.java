package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.Arredondamento;
import br.com.artevidros.business.orcamentos.calculo.CalculoVidro;
import br.com.artevidros.business.orcamentos.calculo.ResultadoVidro;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** HU-10 (T003): cálculo do vidro com os vetores compartilhados com o app. FR-003, FR-004, FR-013 e SC-002. */
class CalculoVidroTest {

    private static final String ARQUIVO = "/calculo/vetores-calculo.json";

    private static List<JsonNode> vetores() throws Exception {
        try (InputStream in = CalculoVidroTest.class.getResourceAsStream(ARQUIVO)) {
            assertThat(in).as("arquivo de vetores").isNotNull();
            List<JsonNode> casos = new ArrayList<>();
            new ObjectMapper().readTree(in).get("vidro").forEach(casos::add);
            return casos;
        }
    }

    @Test
    void arquivoTemOsCasosDoContrato() throws Exception {
        List<String> nomes = vetores().stream().map(v -> v.get("caso").asString()).toList();
        assertThat(nomes).containsExactly("C1", "C2", "C3", "C4", "C5", "C6", "C7", "C8", "C9", "C10", "C11", "C12");
    }

    @Test
    void areaEValorBatemComTodosOsVetores() throws Exception {
        for (JsonNode v : vetores()) {
            String caso = v.get("caso").asString();
            BigDecimal area = CalculoVidro.area(new BigDecimal(v.get("larguraCm").asString()),
                    new BigDecimal(v.get("alturaCm").asString()), v.get("quantidade").asInt());
            assertThat(area).as(caso + " area").isEqualTo(new BigDecimal(v.get("area").asString()));
            assertThat(area.scale()).as(caso + " escala da area").isEqualTo(4);
            BigDecimal valor = CalculoVidro.valor(area, new BigDecimal(v.get("precoM2").asString()));
            assertThat(valor).as(caso + " valor").isEqualTo(new BigDecimal(v.get("valor").asString()));
            assertThat(valor.scale()).as(caso + " escala do valor").isEqualTo(2);
        }
    }

    @Test
    void calcularDevolveAreaAreaExibidaEValor() throws Exception {
        for (JsonNode v : vetores()) {
            String caso = v.get("caso").asString();
            ResultadoVidro r = CalculoVidro.calcular(new BigDecimal(v.get("larguraCm").asString()),
                    new BigDecimal(v.get("alturaCm").asString()), v.get("quantidade").asInt(),
                    new BigDecimal(v.get("precoM2").asString()));
            assertThat(r.area()).as(caso).isEqualTo(new BigDecimal(v.get("area").asString()));
            assertThat(r.areaExibicao()).as(caso).isEqualTo(new BigDecimal(v.get("areaExibicao").asString()));
            assertThat(r.valor()).as(caso).isEqualTo(new BigDecimal(v.get("valor").asString()));
        }
    }

    @Test
    void valorUsaAAreaDeQuatroCasasENaoAExata() {
        // C3: área exata 0,699678 x 450 daria 314,86; a regra usa 0,6997 e dá 314,87
        BigDecimal area = CalculoVidro.area(new BigDecimal("123.4"), new BigDecimal("56.7"), 1);
        assertThat(CalculoVidro.valor(area, new BigDecimal("450.00"))).isEqualTo(new BigDecimal("314.87"));
        // C9: o valor não usa a área exibida (0,01 x 380 = 3,80)
        BigDecimal pequena = CalculoVidro.area(new BigDecimal("12.0"), new BigDecimal("12.0"), 1);
        assertThat(CalculoVidro.valor(pequena, new BigDecimal("380.00"))).isEqualTo(new BigDecimal("5.47"));
    }

    @Test
    void limitesDeQuantidade() {
        assertThat(CalculoVidro.area(new BigDecimal("100.0"), new BigDecimal("100.0"), 1))
                .isEqualTo(new BigDecimal("1.0000"));
        assertThat(CalculoVidro.area(new BigDecimal("100.0"), new BigDecimal("100.0"), 999))
                .isEqualTo(new BigDecimal("999.0000"));
    }

    @Test
    void medidaComMaisDeUmaCasaEArredondadaAUmaCasaAntesDoCalculo() {
        // 100,25 vira 100,3 (HALF_UP); 100,3 x 100,0 = 1,0030
        assertThat(CalculoVidro.area(new BigDecimal("100.25"), new BigDecimal("100.0"), 1))
                .isEqualTo(new BigDecimal("1.0030"));
    }

    @Test
    void tiposSaoBigDecimal() throws Exception {
        assertThat(Arredondamento.area4(BigDecimal.ONE)).isInstanceOf(BigDecimal.class);
        ResultadoVidro r = CalculoVidro.calcular(new BigDecimal("120.0"), new BigDecimal("190.0"), 1,
                new BigDecimal("380.00"));
        assertThat(r.area()).isInstanceOf(BigDecimal.class);
        assertThat(r.valor()).isInstanceOf(BigDecimal.class);
    }
}
