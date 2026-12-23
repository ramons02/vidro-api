package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;

/** HU-15 (T007): repetir a mesma decisão devolve 200 sem mudar data nem usuário; a oposta devolve 409. FR-015. */
class DecisaoIdempotenteTest extends AcompanhamentoTesteBase {

    @Test
    void aprovarDuasVezesNaoMudaDataNemVersao() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        assertThat(status(aprovarBruto(id))).isEqualTo(200);
        var antes = jdbc.queryForMap("SELECT decidido_em, decidido_por, versao FROM orcamentos WHERE id = ?", id);
        var r = aprovarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento aprovado.");
        assertThat(jdbc.queryForMap("SELECT decidido_em, decidido_por, versao FROM orcamentos WHERE id = ?", id)).isEqualTo(antes);
    }

    @Test
    void recusarDuasVezesNaoMudaDataNemUsuario() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        assertThat(status(recusarBruto(id))).isEqualTo(200);
        var antes = jdbc.queryForMap("SELECT decidido_em, decidido_por, versao FROM orcamentos WHERE id = ?", id);
        var r = recusarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento recusado.");
        assertThat(jdbc.queryForMap("SELECT decidido_em, decidido_por, versao FROM orcamentos WHERE id = ?", id)).isEqualTo(antes);
    }

    @Test
    void decisaoOpostaDepoisDeDecidirRecebe409() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        aprovarBruto(id);
        assertThat(status(recusarBruto(id))).isEqualTo(409);
        assertThat(statusDe(id)).isEqualTo("APROVADO");
    }

    @Test
    void duploToqueSimultaneoGravaUmaVez() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        int versaoAntes = jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id);
        CountDownLatch largada = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            resultados.add(pool.submit(() -> {
                largada.await();
                return status(aprovarBruto(id));
            }));
        }
        largada.countDown();
        for (Future<Integer> f : resultados) {
            assertThat(f.get()).isEqualTo(200);
        }
        pool.shutdown();
        assertThat(statusDe(id)).isEqualTo("APROVADO");
        assertThat(jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id)).isEqualTo(
                versaoAntes + 1);
    }
}
