package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** HU-25 (T008): duas saídas simultâneas que excedem o saldo, só uma passa. FR-006, SC-002. */
class ConcorrenciaSaidaTest extends EstoqueTesteBase {

    @Test
    void duasSaidasSimultaneasSoUmaPassa() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        entrada(id, "5");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            resultados.add(pool.submit(() -> {
                largada.await();
                return status(saida(id, "3"));
            }));
        }
        largada.countDown();
        List<Integer> codigos = new ArrayList<>();
        for (Future<Integer> f : resultados) {
            codigos.add(f.get());
        }
        pool.shutdown();
        assertThat(codigos).containsExactlyInAnyOrder(201, 422);
        assertThat(saldo(id)).isEqualByComparingTo("2");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos WHERE tipo = 'SAIDA'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void muitasSaidasNuncaNegativam() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        entrada(id, "7");
        ExecutorService pool = Executors.newFixedThreadPool(8);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            resultados.add(pool.submit(() -> status(saida(id, "1"))));
        }
        int ok = 0;
        for (Future<Integer> f : resultados) {
            if (f.get() == 201) {
                ok++;
            }
        }
        pool.shutdown();
        assertThat(ok).isEqualTo(7);
        assertThat(saldo(id)).isEqualByComparingTo("0");
    }
}
