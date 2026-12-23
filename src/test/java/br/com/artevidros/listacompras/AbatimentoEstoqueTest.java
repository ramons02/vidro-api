package br.com.artevidros.listacompras;

import static br.com.artevidros.listacompras.CompraTeste.*;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-26 (T010): necessário, em estoque e a comprar (mínimo 0), com chave para desligar. FR-007. */
class AbatimentoEstoqueTest {
    private static final String NOME = "Perfil marco Suprema 25 (6 m)";
    private final CompraTeste c = new CompraTeste();

    @Test
    void abateOSaldoDoEstoque() {
        c.estoque.put(21L, bd("2.000"));
        var i = linha(c.calcular(true, perfil(21, "x", "5")), NOME);
        assertThat(i.necessario()).isEqualByComparingTo("5");
        assertThat(i.emEstoque()).isEqualByComparingTo("2");
        assertThat(i.aComprar()).isEqualByComparingTo("3");
        assertThat(i.subtotal()).isEqualByComparingTo("540.00");
    }

    @Test
    void chaveDesligadaIgnoraOEstoque() {
        c.estoque.put(21L, bd("2.000"));
        var l = c.calcular(false, perfil(21, "x", "5"));
        var i = linha(l, NOME);
        assertThat(l.abaterEstoque()).isFalse();
        assertThat(i.emEstoque()).isEqualByComparingTo("0");
        assertThat(i.aComprar()).isEqualByComparingTo("5");
        assertThat(i.subtotal()).isEqualByComparingTo("900.00");
    }

    @Test
    void estoqueMaiorQueONecessarioDeixaAComprarEmZero() {
        c.estoque.put(21L, bd("7.000"));
        var l = c.calcular(true, perfil(21, "x", "5"));
        var i = linha(l, NOME);
        assertThat(i.emEstoque()).isEqualByComparingTo("7");
        assertThat(i.aComprar()).isEqualByComparingTo("0");
        assertThat(i.subtotal()).isEqualByComparingTo("0.00");
        assertThat(l.totalGeral()).isEqualByComparingTo("0.00");
    }

    @Test
    void materialSemItemDeEstoqueTemSaldoZero() {
        var i = linha(c.calcular(true, perfil(21, "x", "5")), NOME);
        assertThat(i.emEstoque()).isEqualByComparingTo("0");
        assertThat(i.aComprar()).isEqualByComparingTo("5");
    }

    @Test
    void vidroAbatidoFicaEmDuasCasasParaCima() {
        c.estoque.put(31L, bd("1.001"));
        var i = linha(c.calcular(true, vidro(31, "3.65")), "Temperado incolor 8mm");
        assertThat(i.aComprar()).isEqualByComparingTo("2.65");
    }

    @Test
    void avisoDeQueOEstoqueNaoEReservadoSoComAChaveLigada() {
        assertThat(c.calcular(true, perfil(21, "x", "1")).avisos()).contains("Estoque não é reservado entre orçamentos.");
        assertThat(c.calcular(false, perfil(21, "x", "1")).avisos())
                .doesNotContain("Estoque não é reservado entre orçamentos.");
    }
}
