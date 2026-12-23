package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** HU-14 (T013): duas assinaturas simultâneas criam apenas um registro. FR-005. */
class DuploEnvioTest extends AssinaturaTesteBase {

    @Test
    void apenasUmRegistroEUmaVersaoAssinada() throws Exception {
        long id = orcamentoEnviado();
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Callable<Integer> c = () -> {
                largada.await();
                return status(assinarBruto(id));
            };
            resultados.add(pool.submit(c));
        }
        largada.countDown();
        int criadas = 0;
        int conflitos = 0;
        for (Future<Integer> f : resultados) {
            int s = f.get();
            if (s == 201) {
                criadas++;
            } else if (s == 409) {
                conflitos++;
            }
        }
        pool.shutdown();
        assertThat(criadas).isEqualTo(1);
        assertThat(conflitos).isEqualTo(3);
        assertThat(totalAssinaturas(id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf WHERE orcamento_id = ? AND assinada", Integer.class, id))
                .isEqualTo(1);
    }
}
