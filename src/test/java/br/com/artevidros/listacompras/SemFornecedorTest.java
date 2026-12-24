package br.com.artevidros.listacompras;

import static br.com.artevidros.listacompras.CompraTeste.*;
import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial;
import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial.Origem;
import org.junit.jupiter.api.Test;

/** HU-26 (T011): grupo "Sem fornecedor" por último, aviso com contagem e material não cadastrado. FR-008 e FR-017. */
class SemFornecedorTest {
    private final CompraTeste c = new CompraTeste();

    @Test
    void materialSemFornecedorVaiParaOGrupoFinalComAviso() {
        NecessidadeMaterial silicone = new NecessidadeMaterial(51L, "Silicone neutro", "un", bd("3"), Origem.ACESSORIO);
        ListaComprasDTO l = c.calcular(false, silicone, perfil(21, "x", "1"), vidro(31, "1.00"));
        var ultimo = l.grupos().get(l.grupos().size() - 1);
        assertThat(ultimo.fornecedorNome()).isEqualTo("Sem fornecedor");
        assertThat(ultimo.fornecedorId()).isNull();
        assertThat(ultimo.itens()).extracting(i -> i.nome()).containsExactly("Silicone neutro");
        assertThat(ultimo.total()).isEqualByComparingTo("66.00");
        assertThat(l.avisos()).contains("1 material sem fornecedor.");
    }

    @Test
    void perfilOuVidroSemMaterialNoCadastroSaiComPrecoZeroENoGrupoSemFornecedor() {
        NecessidadeMaterial perfilSemCadastro = new NecessidadeMaterial(null, "Contramarco Linha X", "barra", bd("2"),
                Origem.PERFIL);
        NecessidadeMaterial vidroSemCadastro = new NecessidadeMaterial(null, "Laminado 6mm", "m²", bd("1.2001"),
                Origem.VIDRO);
        ListaComprasDTO l = c.calcular(true, perfilSemCadastro, vidroSemCadastro, perfil(21, "x", "1"));
        var sem = grupo(l, "Sem fornecedor");
        assertThat(sem.itens()).hasSize(2);
        var p = linha(l, "Contramarco Linha X");
        assertThat(p.cadastrado()).isFalse();
        assertThat(p.materialId()).isNull();
        assertThat(p.precoUnitario()).isEqualByComparingTo("0.00");
        assertThat(p.subtotal()).isEqualByComparingTo("0.00");
        assertThat(p.necessario()).isEqualByComparingTo("2");
        assertThat(p.emEstoque()).isEqualByComparingTo("0");
        assertThat(linha(l, "Laminado 6mm").necessario()).isEqualByComparingTo("1.21");
        assertThat(l.avisos()).contains("2 materiais sem fornecedor.");
    }

    @Test
    void semMateriaisSemFornecedorNaoHaGrupoNemAviso() {
        ListaComprasDTO l = c.calcular(false, perfil(21, "x", "1"));
        assertThat(l.grupos()).extracting(g -> g.fornecedorNome()).doesNotContain("Sem fornecedor");
        assertThat(l.avisos()).isEmpty();
    }
}
