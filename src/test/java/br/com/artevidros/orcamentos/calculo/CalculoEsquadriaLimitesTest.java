package br.com.artevidros.orcamentos.calculo;

import static br.com.artevidros.orcamentos.calculo.VetoresEsquadria.d;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.artevidros.business.orcamentos.calculo.CalculoEsquadria;
import br.com.artevidros.core.exceptions.NegocioException;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-12 (T006): altura menor ou igual ao desconto da linha. FR-011. */
class CalculoEsquadriaLimitesTest {

    @Test
    void alturaNaoMaiorQueODescontoERecusada() throws Exception {
        for (JsonNode v : VetoresEsquadria.casos("erros")) {
            assertThatThrownBy(() -> CalculoEsquadria.calcular(d(v, "larguraCm"), d(v, "alturaCm"), v.get("quantidade").asInt(),
                    VetoresEsquadria.parametros(v), d("380.00")))
                    .as(v.get("caso").asString())
                    .isInstanceOf(NegocioException.class)
                    .hasMessage(v.get("mensagem").asString());
        }
    }

    @Test
    void alturaIgualAoDescontoTambemERecusada() throws Exception {
        JsonNode v = VetoresEsquadria.casos("erros").get(0);
        assertThatThrownBy(() -> CalculoEsquadria.calcular(d("100.0"), d("4.0"), 1, VetoresEsquadria.parametros(v), d("380.00")))
                .isInstanceOf(NegocioException.class);
    }

    @Test
    void alturaUmDecimoAcimaDoDescontoPassa() throws Exception {
        JsonNode v = VetoresEsquadria.casos("erros").get(0);
        assertThatCode(() -> CalculoEsquadria.calcular(d("100.0"), d("4.1"), 1, VetoresEsquadria.parametros(v), d("380.00")))
                .doesNotThrowAnyException();
        assertThat(CalculoEsquadria.montante(d("4.1"), d("4.0"))).isEqualTo(d("0.1"));
    }
}
