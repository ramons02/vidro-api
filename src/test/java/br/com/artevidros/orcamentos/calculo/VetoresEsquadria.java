package br.com.artevidros.orcamentos.calculo;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.ParametrosEsquadria;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Leitura do arquivo de vetores da esquadria, compartilhado com o app. */
final class VetoresEsquadria {
    private static final String ARQUIVO = "/calculo/vetores-esquadria.json";

    private VetoresEsquadria() {}

    static List<JsonNode> casos(String secao) throws Exception {
        try (InputStream in = VetoresEsquadria.class.getResourceAsStream(ARQUIVO)) {
            assertThat(in).as("arquivo de vetores").isNotNull();
            List<JsonNode> lista = new ArrayList<>();
            new ObjectMapper().readTree(in).get(secao).forEach(lista::add);
            return lista;
        }
    }

    static JsonNode caso(String nome) throws Exception {
        return casos("esquadria").stream().filter(v -> v.get("caso").asString().equals(nome)).findFirst().orElseThrow();
    }

    static BigDecimal d(String texto) {
        return new BigDecimal(texto);
    }

    static BigDecimal d(JsonNode v, String campo) {
        return new BigDecimal(v.get(campo).asString());
    }

    static ParametrosEsquadria parametros(JsonNode v) {
        return new ParametrosEsquadria(v.get("folhas").asInt(), v.get("meiaEsquadria").asBoolean(), v.get("linha").asString(),
                d(v, "precoMetro"), d(v, "trespasseCm"), d(v, "descontoAlturaCm"));
    }
}
