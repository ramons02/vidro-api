package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** HU-18 (T008): entrega única e definitiva. FR-007 e SC-004. */
class EntregaDefinitivaTest extends GuiaObraTesteBase {

    private long entregue() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        assertThat(status(entregarBruto(id))).isEqualTo(201);
        return id;
    }

    @Test
    void segundaAssinaturaRecebe409() throws Exception {
        long id = entregue();
        var r = entregarBruto(id);
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A entrega já foi assinada.");
        assertThat(totalEntregas(id)).isEqualTo(1);
    }

    @Test
    void marcarOuDesmarcarDepoisDaEntregaRecebe409() throws Exception {
        long id = entregue();
        long etapa = etapasIds(id).get(0);
        for (boolean valor : new boolean[] {false, true}) {
            var r = marcarBruto(id, etapa, valor);
            assertThat(status(r)).isEqualTo(409);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A entrega já foi assinada.");
        }
        assertThat(jdbc.queryForObject("SELECT concluida FROM guia_etapas WHERE id = ?", Boolean.class, etapa)).isTrue();
    }

    @Test
    void duploToqueRegistraUmaUnicaEntrega() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        int criadas = 0;
        int conflitos = 0;
        try {
            java.util.List<Callable<Integer>> chamadas = java.util.stream.IntStream.range(0, 4)
                    .<Callable<Integer>>mapToObj(i -> () -> status(entregarBruto(id))).toList();
            for (Future<Integer> f : pool.invokeAll(chamadas)) {
                int s = f.get();
                if (s == 201) {
                    criadas++;
                } else if (s == 409) {
                    conflitos++;
                }
            }
        } finally {
            pool.shutdown();
        }
        assertThat(criadas).isEqualTo(1);
        assertThat(conflitos).isEqualTo(3);
        assertThat(totalEntregas(id)).isEqualTo(1);
    }

    @Test
    void guiaContinuaLegivelDepoisDaEntrega() throws Exception {
        long id = entregue();
        assertThat(status(guiaBruta(id))).isEqualTo(200);
        assertThat(lista(guia(id), "INSTALADOR").get("concluidas").asInt()).isEqualTo(7);
    }
}
