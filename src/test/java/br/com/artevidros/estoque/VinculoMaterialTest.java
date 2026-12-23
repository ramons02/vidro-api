package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import br.com.artevidros.business.estoque.vinculo.VinculoMaterialEstoque;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** HU-25 (T038): contrato de vínculo com materiais (HU-06). */
class VinculoMaterialTest extends EstoqueTesteBase {
    @Autowired
    VinculoMaterialEstoque vinculo;

    @Test
    void materialSemItemNaoEstaEmUso() throws Exception {
        assertThat(vinculo.emUso(vidro("Incolor 8mm"))).isFalse();
    }

    @Test
    void materialComItemRespondeEmUsoMesmoComItemInativo() throws Exception {
        long m = ferragem("Roldana");
        long id = item(m, "0");
        assertThat(vinculo.emUso(m)).isTrue();
        chamar(patch("/api/estoque/" + id + "/toggle-status"));
        assertThat(vinculo.emUso(m)).isTrue();
    }

    @Test
    void removerMaterialComEstoqueRecebe409() throws Exception {
        long m = ferragem("Roldana");
        item(m, "0");
        assertThat(status(chamar(delete("/api/materiais/" + m)))).isEqualTo(409);
    }
}
