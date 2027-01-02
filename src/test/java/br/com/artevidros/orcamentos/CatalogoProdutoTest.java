package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.orcamentos.CatalogoProduto;
import java.util.List;
import org.junit.jupiter.api.Test;

/** HU-36 (T002): catálogo de produtos, modelos e folhas. FR-002. */
class CatalogoProdutoTest {

    @Test
    void temOsOnzeProdutosEOsVinteEUmModelosComAsFolhasDaSpec() {
        List<String> linhas = CatalogoProduto.MODELOS.entrySet().stream()
                .map(e -> e.getValue().produto() + " " + e.getKey() + " " + e.getValue().folhas()).toList();
        assertThat(linhas).containsExactlyInAnyOrder(
                "JANELA janela-correr [2, 3, 4, 6]", "JANELA janela-maximar [1]", "JANELA janela-basculante [1]",
                "JANELA janela-pivotante [1]", "JANELA janela-fixa [1]", "JANELA janela-abrir [1, 2]",
                "PORTA porta-abrir [1]", "PORTA porta-pivotante [1]", "PORTA porta-correr [2, 3, 4]",
                "PORTA porta-camarao [3, 4]", "BOX box-frontal [2]", "BOX box-canto [3, 4]", "BOX box-abrir [1, 2]",
                "GUARDA_CORPO guarda-corpo [2, 3, 4, 6]", "SACADA sacada [4, 6, 8]", "DIVISORIA divisoria [1, 2, 3, 4]",
                "VITRINE vitrine [1]", "FACHADA fachada [1]", "VIDRO_AVULSO vidro-liso [1]", "ESPELHO espelho [1]",
                "TAMPO tampo [1]");
        assertThat(CatalogoProduto.MODELOS.values().stream().map(CatalogoProduto.Modelo::produto).distinct()).hasSize(11);
    }

    @Test
    void recusaCombinacaoForaDoCatalogo() {
        assertThat(CatalogoProduto.existeProduto("JANELA")).isTrue();
        assertThat(CatalogoProduto.existeProduto("PORTAO")).isFalse();
        assertThat(CatalogoProduto.modeloDe("JANELA", "janela-correr")).isNotNull();
        assertThat(CatalogoProduto.modeloDe("PORTA", "janela-correr")).isNull();
        assertThat(CatalogoProduto.modeloDe("JANELA", null)).isNull();
        assertThat(CatalogoProduto.existeCor("PRETO")).isTrue();
        assertThat(CatalogoProduto.existeCor("ROSA")).isFalse();
    }

    @Test
    void descreveComoNaProposta() {
        assertThat(CatalogoProduto.descricao("janela-correr", 4, "PRETO")).isEqualTo("Janela de correr, 4 folhas, ferragens pretas");
        assertThat(CatalogoProduto.descricao("porta-abrir", 1, "CROMADO")).isEqualTo("Porta de abrir, ferragens cromadas");
        assertThat(CatalogoProduto.descricao("box-frontal", 2, "BRANCO")).isEqualTo("Box frontal, 2 folhas, ferragens brancas");
        assertThat(CatalogoProduto.descricao("espelho", 1, "BRONZE")).isEqualTo("Espelho, ferragens em bronze");
    }
}
