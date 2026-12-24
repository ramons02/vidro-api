package br.com.artevidros.listacompras;

import static br.com.artevidros.listacompras.CompraTeste.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import org.junit.jupiter.api.Test;

/** HU-26 (T008): ferragens e acessórios entram com a quantidade dos itens, só quando o orçamento os tem. FR-004. */
class FerragensTest {
    private final CompraTeste c = new CompraTeste();

    @Test
    void ferragemEntraComAQuantidadeInformada() {
        var i = linha(c.calcular(true, ferragem(41, "8")), "Roldana dupla");
        assertThat(i.necessario()).isEqualByComparingTo("8");
        assertThat(i.unidade()).isEqualTo("un");
        assertThat(i.subtotal()).isEqualByComparingTo("100.00");
    }

    @Test
    void semFerragemNaoHaGrupoDeFerragens() {
        ListaComprasDTO l = c.calcular(true, perfil(21, "x", "1"));
        assertThat(l.grupos()).extracting(g -> g.fornecedorNome()).doesNotContain("Ferragens Exemplo");
    }
}
