package br.com.artevidros.orcamentos.calculo;

import static br.com.artevidros.orcamentos.calculo.VetoresEsquadria.d;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.calculo.CalculoEsquadria;
import br.com.artevidros.business.orcamentos.calculo.Corte;
import br.com.artevidros.business.orcamentos.calculo.ResultadoEsquadria;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-12 (T002): marco e folhas, com quantidades, medidas e ângulos dos vetores. FR-002, FR-003, FR-004, CA-2, CA-3. */
class CalculoEsquadriaCortesTest {

    static ResultadoEsquadria calcular(JsonNode v) {
        return CalculoEsquadria.calcular(d(v, "larguraCm"), d(v, "alturaCm"), v.get("quantidade").asInt(),
                VetoresEsquadria.parametros(v), d(v, "precoM2Vidro"));
    }

    @Test
    void todosOsVetoresGeramAListaDeCorteEsperada() throws Exception {
        List<JsonNode> casos = VetoresEsquadria.casos("esquadria");
        assertThat(casos).hasSizeGreaterThanOrEqualTo(7);
        for (JsonNode v : casos) {
            String caso = v.get("caso").asString();
            List<Corte> cortes = calcular(v).cortes();
            assertThat(cortes).as(caso).hasSize(v.get("cortes").size());
            for (int i = 0; i < cortes.size(); i++) {
                JsonNode e = v.get("cortes").get(i);
                Corte c = cortes.get(i);
                assertThat(c.ordem()).as(caso + " ordem").isEqualTo(i + 1);
                assertThat(c.peca()).as(caso + " peca").isEqualTo(e.get("peca").asString());
                assertThat(c.perfil()).as(caso + " perfil").isEqualTo(e.get("perfil").asString());
                assertThat(c.quantidade()).as(caso + " quantidade").isEqualTo(e.get("quantidade").asInt());
                assertThat(c.medidaCm()).as(caso + " medida").isEqualTo(d(e, "medidaCm"));
                assertThat(c.anguloGraus()).as(caso + " angulo").isEqualTo(e.get("anguloGraus").asInt());
            }
        }
    }

    @Test
    void marcoEmMeiaEsquadriaFicaEm45EAsFolhasEm90() throws Exception {
        List<Corte> c = calcular(VetoresEsquadria.caso("V1")).cortes();
        assertThat(c.get(0).anguloGraus()).isEqualTo(45);
        assertThat(c.get(1).anguloGraus()).isEqualTo(45);
        assertThat(c.get(2).anguloGraus()).isEqualTo(90);
        assertThat(c.get(3).anguloGraus()).isEqualTo(90);
    }

    @Test
    void semMeiaEsquadriaOMarcoSaiEm90() throws Exception {
        List<Corte> c = calcular(VetoresEsquadria.caso("V6")).cortes();
        assertThat(c).allMatch(x -> x.anguloGraus() == 90);
    }

    @Test
    void quantidadeDoItemMultiplicaTodasAsPecas() throws Exception {
        List<Corte> c = calcular(VetoresEsquadria.caso("V2")).cortes();
        assertThat(c.get(0).quantidade()).isEqualTo(4);
        assertThat(c.get(2).quantidade()).isEqualTo(8);
    }

    @Test
    void umaFolhaTemDuasTravessasEDoisMontantes() throws Exception {
        List<Corte> c = calcular(VetoresEsquadria.caso("V5")).cortes();
        assertThat(c.get(2).quantidade()).isEqualTo(2);
        assertThat(c.get(3).quantidade()).isEqualTo(2);
        assertThat(c.get(2).medidaCm()).isEqualTo(d(VetoresEsquadria.caso("V5").get("cortes").get(2), "medidaCm"));
    }
}
