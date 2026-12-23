package br.com.artevidros.listacompras;

import static br.com.artevidros.listacompras.CompraTeste.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import org.junit.jupiter.api.Test;

/** HU-26 (T005): materiais agrupados por fornecedor com quantidade, unidade, preço e subtotal. FR-001 e CA-1. */
class AgrupamentoTest {
    private final CompraTeste c = new CompraTeste();

    @Test
    void agrupaPorFornecedorEmOrdemAlfabeticaComLinhasPorNome() {
        ListaComprasDTO l = c.calcular(true, perfil(22, "x", "2"), vidro(31, "3.65"), perfil(21, "x", "3"),
                ferragem(41, "8"));
        assertThat(l.grupos()).extracting(g -> g.fornecedorNome()).containsExactly("Ferragens Exemplo",
                "Fornecedor Exemplo de Alumínio", "Vidraçaria Exemplo");
        assertThat(grupo(l, "Fornecedor Exemplo de Alumínio").itens()).extracting(i -> i.nome())
                .containsExactly("Perfil marco Suprema 25 (6 m)", "Perfil travessa Suprema 25 (6 m)");
        assertThat(grupo(l, "Fornecedor Exemplo de Alumínio").fornecedorId()).isEqualTo(ALUMINIO);
    }

    @Test
    void cadaLinhaTemMaterialUnidadePrecoQuantidadeESubtotal() {
        ListaComprasDTO l = c.calcular(true, perfil(21, "x", "5"));
        var i = linha(l, "Perfil marco Suprema 25 (6 m)");
        assertThat(i.materialId()).isEqualTo(21L);
        assertThat(i.unidade()).isEqualTo("barra");
        assertThat(i.necessario()).isEqualByComparingTo("5");
        assertThat(i.precoUnitario()).isEqualByComparingTo("180.00");
        assertThat(i.subtotal()).isEqualByComparingTo("900.00");
        assertThat(i.cadastrado()).isTrue();
        assertThat(l.orcamentoId()).isEqualTo(144L);
        assertThat(l.numero()).isEqualTo("0144");
    }

    @Test
    void mesmoMaterialDeFontesDiferentesEhSomadoUmaVez() {
        ListaComprasDTO l = c.calcular(true, ferragem(41, "8"), ferragem(41, "4"));
        assertThat(grupo(l, "Ferragens Exemplo").itens()).hasSize(1);
        assertThat(linha(l, "Roldana dupla").necessario()).isEqualByComparingTo("12");
    }

    @Test
    void semNecessidadesNaoHaGrupos() {
        ListaComprasDTO l = c.calcular(true);
        assertThat(l.grupos()).isEmpty();
        assertThat(l.totalGeral()).isEqualByComparingTo("0.00");
    }
}
