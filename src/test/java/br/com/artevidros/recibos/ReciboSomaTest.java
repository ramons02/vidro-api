package br.com.artevidros.recibos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.contratos.DocumentosTesteBase;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-27 (T018): soma dos recibos ativos limitada ao valor do orçamento, inclusive em gravações simultâneas. FR-006. */
class ReciboSomaTest extends DocumentosTesteBase {
    private static final String MSG = "A soma dos recibos não pode passar do valor do orçamento.";

    @Test
    void somaIgualAoTotalPassaEUmCentavoAMaisNao() throws Exception {
        assertThat(status(reciboBruto(orcamentoId, "4599.99", "Parcela", LocalDate.now().toString()))).isEqualTo(201);
        MvcResult estoura = reciboBruto(orcamentoId, "0.02", "Parcela", LocalDate.now().toString());
        assertThat(status(estoura)).isEqualTo(422);
        assertThat(corpo(estoura).get("mensagem").asString()).isEqualTo(MSG);
        assertThat(status(reciboBruto(orcamentoId, "0.01", "Parcela", LocalDate.now().toString()))).isEqualTo(201);
        assertThat(resumoRecibos().get("saldoSemRecibo").decimalValue()).isEqualByComparingTo("0.00");
    }

    @Test
    void valorMaiorQueOTotalNoPrimeiroReciboERecusado() throws Exception {
        MvcResult r = reciboBruto(orcamentoId, "4600.01", "Tudo", LocalDate.now().toString());
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG);
    }

    @Test
    void duasGravacoesSimultaneasQueEstourariamGravamSoUma() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            CountDownLatch largada = new CountDownLatch(1);
            List<Future<Integer>> resultados = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                Callable<Integer> tarefa = () -> {
                    largada.await();
                    return status(reciboBruto(orcamentoId, "3000.00", "Parcela", LocalDate.now().toString()));
                };
                resultados.add(pool.submit(tarefa));
            }
            largada.countDown();
            int criados = 0;
            int recusados = 0;
            for (Future<Integer> f : resultados) {
                int s = f.get();
                if (s == 201) {
                    criados++;
                } else if (s == 422) {
                    recusados++;
                }
            }
            assertThat(criados).isEqualTo(1);
            assertThat(recusados).isEqualTo(3);
        } finally {
            pool.shutdownNow();
        }
        assertThat(jdbc.queryForObject("SELECT sum(valor) FROM recibos WHERE ativo", java.math.BigDecimal.class))
                .isEqualByComparingTo("3000.00");
    }
}
