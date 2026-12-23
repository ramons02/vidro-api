package br.com.artevidros.planocorte;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-17 (T009): agrupamento por perfil e cor, compartilhamento entre itens e quantidade total sem multiplicar. FR-003 e FR-014. */
class AgrupamentoTest extends PlanoCorteTesteBase {

    @Test
    void itensComMesmoPerfilECorCompartilhamBarras() throws Exception {
        long id = aprovado(itemV1(), itemV1());
        JsonNode p = plano(id);
        assertThat(p.get("grupos")).hasSize(3);
        JsonNode marco = grupo(p, "Marco Suprema 25", "Branco");
        assertThat(marco.get("totalPecas").asInt()).isEqualTo(8);
        assertThat(marco.get("barras")).hasSize(3);
        assertThat(marco.get("barras").get(0).get("pecas").get(0).get("itemId").asLong()).isEqualTo(itensDe(id).get(0));
        assertThat(marco.get("barras").get(1).get("pecas").get(0).get("itemId").asLong()).isEqualTo(itensDe(id).get(1));
        assertThat(p.get("linhasUsadas")).hasSize(1);
    }

    @Test
    void coresDiferentesNuncaCompartilhamBarra() throws Exception {
        long outra = jdbc.queryForObject("SELECT id FROM cores_aluminio WHERE nome <> 'Branco' ORDER BY id LIMIT 1", Long.class);
        String nomeOutra = jdbc.queryForObject("SELECT nome FROM cores_aluminio WHERE id = ?", String.class, outra);
        long id = aprovado(itemV1(), itemEsquadria(vidroId, "200.0", "120.0", 1, janela4, suprema, outra));
        JsonNode p = plano(id);
        assertThat(p.get("grupos")).hasSize(6);
        assertThat(grupo(p, "Marco Suprema 25", "Branco").get("barras")).hasSize(2);
        assertThat(grupo(p, "Marco Suprema 25", nomeOutra).get("barras")).hasSize(2);
        assertThat(p.get("totalBarras").asInt()).isEqualTo(10);
    }

    @Test
    void quantidadeDaListaDeCorteJaEhTotalENaoMultiplicaDeNovo() throws Exception {
        long id = aprovado(itemEsquadria(vidroId, "200.0", "120.0", 2, janela4, suprema, corBranco));
        long item = itensDe(id).get(0);
        int pecasNaLista = jdbc.queryForObject("SELECT sum(quantidade) FROM orcamento_item_cortes WHERE item_id = ? AND ativo",
                Integer.class, item);
        JsonNode p = plano(id);
        int pecasNoPlano = 0;
        for (JsonNode g : p.get("grupos")) {
            pecasNoPlano += g.get("totalPecas").asInt();
        }
        assertThat(pecasNoPlano).isEqualTo(pecasNaLista).isEqualTo(40);
        assertThat(p.get("totalPerfilMetros").asString()).isEqualTo("39.84");
    }

    @Test
    void registroInativoDeCorteNaoEntra() throws Exception {
        long id = aprovadoReferencia();
        long item = itensDe(id).get(0);
        jdbc.update("UPDATE orcamento_item_cortes SET ativo = false WHERE item_id = ? AND perfil LIKE 'Travessa%'", item);
        JsonNode p = plano(id);
        assertThat(p.get("grupos")).hasSize(2);
        assertThat(p.get("totalBarras").asInt()).isEqualTo(4);
    }
}
