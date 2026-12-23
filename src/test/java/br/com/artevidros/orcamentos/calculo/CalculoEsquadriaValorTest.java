package br.com.artevidros.orcamentos.calculo;

import static br.com.artevidros.orcamentos.calculo.VetoresEsquadria.d;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.ResultadoEsquadria;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-12 (T004): metros de perfil, valor do perfil, do vidro e do item. FR-005, FR-006, FR-009, CA-4, CA-5. */
class CalculoEsquadriaValorTest {

    @Test
    void v1EV2ConferemComAEspecificacao() throws Exception {
        ResultadoEsquadria v1 = CalculoEsquadriaCortesTest.calcular(VetoresEsquadria.caso("V1"));
        assertThat(v1.perfilTotalExibicao()).isEqualTo(d("19.92"));
        assertThat(v1.valorPerfil()).isEqualTo(d("756.96"));
        assertThat(v1.valorVidro()).isEqualTo(d("912.00"));
        assertThat(v1.valorItem()).isEqualTo(d("1668.96"));
        ResultadoEsquadria v2 = CalculoEsquadriaCortesTest.calcular(VetoresEsquadria.caso("V2"));
        assertThat(v2.perfilTotalExibicao()).isEqualTo(d("23.92"));
        assertThat(v2.valorPerfil()).isEqualTo(d("1243.84"));
        assertThat(v2.valorVidro()).isEqualTo(d("1260.00"));
        assertThat(v2.valorItem()).isEqualTo(d("2503.84"));
    }

    @Test
    void todosOsVetoresBatemNosTotais() throws Exception {
        for (JsonNode v : VetoresEsquadria.casos("esquadria")) {
            String caso = v.get("caso").asString();
            ResultadoEsquadria r = CalculoEsquadriaCortesTest.calcular(v);
            assertThat(r.perfilTotalM()).as(caso + " metros").isEqualTo(d(v, "perfilTotalM"));
            assertThat(r.perfilTotalExibicao()).as(caso + " exibicao").isEqualTo(d(v, "perfilTotalExibicao"));
            assertThat(r.valorPerfil()).as(caso + " perfil").isEqualTo(d(v, "valorPerfil"));
            assertThat(r.valorVidro()).as(caso + " vidro").isEqualTo(d(v, "valorVidro"));
            assertThat(r.valorItem()).as(caso + " item").isEqualTo(d(v, "valorItem"));
            assertThat(r.valorItem()).as(caso + " soma").isEqualTo(r.valorVidro().add(r.valorPerfil()));
        }
    }

    @Test
    void vidroUsaARegraDaHu11() throws Exception {
        ResultadoEsquadria r = CalculoEsquadriaCortesTest.calcular(VetoresEsquadria.caso("V2"));
        assertThat(r.area()).isEqualTo(d("3.0000"));
        assertThat(r.area().scale()).isEqualTo(4);
    }
}
