package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-16 (T015): a lista é montada a cada abertura. FR-010 e CA-4. */
class RecalculoTest extends TemperaTesteBase {

    @Test
    void trocaDeFornecedorDoMaterialAparecePorAbertura() throws Exception {
        garantirFornecedores();
        long a = fornecedor("Fornecedor A", "(31) 90000-0001");
        long b = fornecedor("Fornecedor B", "(31) 90000-0002");
        vincular(vidroId, a);
        long id = aprovado(itemAvulso());
        assertThat(projeto(id).get("grupos").get(0).get("fornecedor").get("nome").asString()).isEqualTo("Fornecedor A");
        vincular(vidroId, b);
        assertThat(projeto(id).get("grupos").get(0).get("fornecedor").get("nome").asString()).isEqualTo("Fornecedor B");
    }

    @Test
    void materialQueDeixaDeSerTemperadoSaiDaLista() throws Exception {
        long id = aprovado(itemAvulso());
        assertThat(projeto(id).get("grupos")).hasSize(1);
        jdbc.update("UPDATE materiais SET temperado = false WHERE id = ?", vidroId);
        JsonNode p = projeto(id);
        assertThat(p.get("grupos")).isEmpty();
        assertThat(p.get("itensForaDaTempera").asInt()).isEqualTo(1);
    }

    @Test
    void itemInativoENaoEntra() throws Exception {
        long id = aprovado(itemAvulso(), itemV1());
        long inativo = itensDe(id).get(0);
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE id = ?", inativo);
        JsonNode p = projeto(id);
        assertThat(peca(p, inativo)).isNull();
        assertThat(p.get("grupos").get(0).get("pecas")).hasSize(1);
    }

    @Test
    void lapidacaoEFurosPermanecemLigadosAoItem() throws Exception {
        long id = aprovado(itemAvulso());
        long item = itensDe(id).get(0);
        salvarItemBruto(id, item, "{\"lapidacao\":\"POLIDA\",\"furosQuantidade\":2,\"furoDiametroMm\":\"12.0\"}");
        jdbc.update("UPDATE materiais SET espessura_mm = 10 WHERE id = ?", vidroId);
        JsonNode p = peca(projeto(id), item);
        assertThat(p.get("espessuraMm").asInt()).isEqualTo(10);
        assertThat(p.get("lapidacao").asString()).isEqualTo("POLIDA");
        assertThat(p.get("furosQuantidade").asInt()).isEqualTo(2);
    }
}
