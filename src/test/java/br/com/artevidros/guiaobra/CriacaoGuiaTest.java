package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-18 (T003): criação da guia na primeira abertura, sem duplicar. FR-002, CA-1, CA-3 e CA-4. */
class CriacaoGuiaTest extends GuiaObraTesteBase {

    @Test
    void primeiraAberturaCriaAsEtapasDasDuasListas() throws Exception {
        long id = comEsquadria();
        assertThat(etapasIds(id)).isEmpty();
        JsonNode g = guia(id);
        assertThat(g.get("tipoGuia").asString()).isEqualTo("ESQUADRIA");
        assertThat(descricoes(lista(g, "INSTALADOR"))).isEqualTo(INSTALADOR_ESQUADRIA);
        assertThat(descricoes(lista(g, "CLIENTE"))).isEqualTo(CLIENTE);
        assertThat(lista(g, "INSTALADOR").get("total").asInt()).isEqualTo(7);
        assertThat(lista(g, "INSTALADOR").get("concluidas").asInt()).isZero();
        assertThat(lista(g, "CLIENTE").get("total").asInt()).isEqualTo(5);
        assertThat(g.get("podeAssinar").asBoolean()).isFalse();
        assertThat(g.get("entrega").isNull()).isTrue();
        assertThat(g.get("numero").asString()).matches("#\\d{4}");
        assertThat(g.get("cliente").asString()).isEqualTo("Maria Fernandes");
        assertThat(etapasIds(id)).hasSize(12);
    }

    @Test
    void aberturaRepetidaNaoDuplica() throws Exception {
        long id = comEsquadria();
        guia(id);
        guia(id);
        guia(id);
        assertThat(etapasIds(id)).hasSize(12);
    }

    @Test
    void aberturaSimultaneaNaoDuplica() throws Exception {
        long id = comEsquadria();
        ExecutorService pool = Executors.newFixedThreadPool(6);
        try {
            List<Callable<Integer>> chamadas = java.util.stream.IntStream.range(0, 6)
                    .<Callable<Integer>>mapToObj(i -> () -> status(guiaBruta(id))).toList();
            for (Future<Integer> f : pool.invokeAll(chamadas)) {
                assertThat(f.get()).isEqualTo(200);
            }
        } finally {
            pool.shutdown();
        }
        assertThat(etapasIds(id)).hasSize(12);
    }
}
