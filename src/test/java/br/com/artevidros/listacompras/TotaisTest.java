package br.com.artevidros.listacompras;

import static br.com.artevidros.listacompras.CompraTeste.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.listacompras.CalculoListaCompras.MaterialCompra;
import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import org.junit.jupiter.api.Test;

/** HU-26 (T009): subtotal, total por fornecedor e total geral em BigDecimal, meio para cima. FR-005, FR-013, CA-4. */
class TotaisTest {
    private final CompraTeste c = new CompraTeste();

    @Test
    void totaisPorFornecedorETotalGeral() {
        ListaComprasDTO l = c.calcular(false, perfil(21, "x", "5"), perfil(22, "x", "2"), vidro(31, "3.65"),
                ferragem(41, "8"));
        assertThat(grupo(l, "Fornecedor Exemplo de Alumínio").total()).isEqualByComparingTo("1200.00");
        assertThat(grupo(l, "Vidraçaria Exemplo").total()).isEqualByComparingTo("1387.00");
        assertThat(grupo(l, "Ferragens Exemplo").total()).isEqualByComparingTo("100.00");
        assertThat(l.totalGeral()).isEqualByComparingTo("2687.00");
    }

    @Test
    void subtotalArredondaMeioParaCimaEmDuasCasas() {
        c.materiais.put(61L, new MaterialCompra(61, "Vidro de vetor", "m²", bd("0.10"), 4L, "Vidraçaria Exemplo"));
        // 10,25 x 0,10 = 1,025 -> 1,03 (meio para cima; o arredondamento bancário daria 1,02)
        var i = linha(c.calcular(false, vidro(61, "10.25")), "Vidro de vetor");
        assertThat(i.subtotal()).isEqualByComparingTo("1.03");
        assertThat(i.subtotal().scale()).isEqualTo(2);
    }

    @Test
    void totalGeralEhASomaDosTotaisDosGruposSemDiferencaDeCentavos() {
        c.materiais.put(61L, new MaterialCompra(61, "Vidro A", "m²", bd("19.99"), 4L, "Vidraçaria Exemplo"));
        c.materiais.put(62L, new MaterialCompra(62, "Vidro B", "m²", bd("100.10"), 4L, "Vidraçaria Exemplo"));
        ListaComprasDTO l = c.calcular(false, vidro(61, "3.33"), vidro(62, "1.15"));
        // 3,33 x 19,99 = 66,5667 -> 66,57; 1,15 x 100,10 = 115,115 -> 115,12
        assertThat(grupo(l, "Vidraçaria Exemplo").total()).isEqualByComparingTo("181.69");
        assertThat(l.totalGeral()).isEqualByComparingTo("181.69");
        assertThat(l.totalGeral().scale()).isEqualTo(2);
    }
}
