package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-28 (T011): a resposta pública não traz cliente, valores, número nem observações. FR-005, SC-003. */
class PublicoSemDadosPessoaisTest extends Projeto3dTesteBase {

    @Test
    void respostaNaoContemDadoPessoalValorNumeroNemObservacao() throws Exception {
        long id = orcamentoMisto();
        link(id);
        String bruto = publico(tokenVigente(id)).getResponse().getContentAsString();
        assertThat(bruto).doesNotContain("Maria Fernandes", "Maria Teste", "31988221010", "5531988221010",
                "maria@exemplo.com.br", "Rua das Flores", "Belo Horizonte", "R$", "Box de banheiro", "#0001", "0001");

        JsonNode dados = json.readTree(bruto).get("dados");
        assertThat(nomes(dados)).containsExactlyInAnyOrder("empresa", "itens", "ambiente");
        for (JsonNode item : dados.get("itens")) {
            assertThat(nomes(item)).containsExactlyInAnyOrder("tipo", "rotulo", "folhas", "corPerfil", "vidro", "larguraCm",
                    "alturaCm", "quantidade", "modelo", "categoria", "modeloPeca", "corFerragem");
        }
    }

    private static List<String> nomes(JsonNode no) {
        List<String> r = new ArrayList<>();
        no.propertyNames().forEach(r::add);
        return r;
    }
}
