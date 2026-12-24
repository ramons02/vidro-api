package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.estoque.EstoqueValidation;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-25 (T006): data do movimento. FR-004. */
class MovimentoDataTest extends EstoqueTesteBase {

    @Test
    void semDataUsaHoje() throws Exception {
        long id = item(ferragem("Roldana exemplo"), "0");
        MvcResult r = entrada(id, "2");
        assertThat(status(r)).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT data_movimento FROM estoque_movimentos", LocalDate.class)).isEqualTo(hoje());
    }

    @Test
    void dataPassadaEAceita() throws Exception {
        long id = item(ferragem("Roldana exemplo"), "0");
        LocalDate ontem = hoje().minusDays(1);
        assertThat(status(movimentar(id, "ENTRADA", "2", ontem.toString(), null))).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT data_movimento FROM estoque_movimentos", LocalDate.class)).isEqualTo(ontem);
    }

    @Test
    void dataFuturaERecusadaESaldoNaoMuda() throws Exception {
        long id = item(ferragem("Roldana exemplo"), "0");
        MvcResult r = movimentar(id, "ENTRADA", "2", hoje().plusDays(1).toString(), null);
        assertThat(status(r)).isEqualTo(400);
        assertThat(mensagem(r)).isEqualTo("A data não pode ser futura.");
        assertThat(saldo(id)).isEqualByComparingTo("0");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos", Integer.class)).isZero();
    }

    @Test
    void validacaoDeDataEmUnidade() {
        EstoqueValidation v = new EstoqueValidation();
        assertThat(v.data(null)).isEqualTo(hoje());
        assertThat(v.data(hoje())).isEqualTo(hoje());
    }
}
