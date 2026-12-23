package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-25 (T007): saída maior que o saldo. FR-006, CA-4. */
class SaidaNegativaTest extends EstoqueTesteBase {

    @Test
    void saidaMaiorQueOSaldoRecebe422ESaldoNaoMuda() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        entrada(id, "3");
        MvcResult r = saida(id, "5");
        assertThat(status(r)).isEqualTo(422);
        assertThat(mensagem(r)).isEqualTo("Saída maior que o estoque. Disponível: 3 un.");
        assertThat(saldo(id)).isEqualByComparingTo("3");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos", Integer.class)).isEqualTo(1);
    }

    @Test
    void saidaIgualAoSaldoZeraOItem() throws Exception {
        long id = item(ferragem("Fecho exemplo"), "0");
        entrada(id, "3");
        assertThat(status(saida(id, "3"))).isEqualTo(201);
        assertThat(saldo(id)).isEqualByComparingTo("0");
    }

    @Test
    void mensagemDeMetroQuadradoUsaVirgulaEUnidade() throws Exception {
        long id = item(vidro("Incolor 8mm"), "0");
        entrada(id, "2.5");
        MvcResult r = saida(id, "2.501");
        assertThat(status(r)).isEqualTo(422);
        assertThat(mensagem(r)).isEqualTo("Saída maior que o estoque. Disponível: 2,5 m².");
    }

    @Test
    void mensagemDeBarraEKit() throws Exception {
        long id = item(perfil("Perfil exemplo"), "0");
        MvcResult r = saida(id, "1");
        assertThat(mensagem(r)).isEqualTo("Saída maior que o estoque. Disponível: 0 barra.");
    }
}
