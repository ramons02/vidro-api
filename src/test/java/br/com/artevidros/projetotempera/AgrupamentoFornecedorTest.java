package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-16 (T013): agrupamento por fornecedor, grupo "Sem fornecedor" e áreas. FR-008 e CA-2. */
class AgrupamentoFornecedorTest extends TemperaTesteBase {

    @Test
    void agrupaPorFornecedorDoMaterialComAreaPorGrupo() throws Exception {
        garantirFornecedores();
        long bh = fornecedor("Vidros BH Têmpera", "(31) 90000-0000");
        long outro = fornecedor("Beneficiadora Alfa", null);
        long vidro10 = cadastrarMaterial("Temperado verde 10mm", "VIDRO", "M2", "450.00");
        jdbc.update("UPDATE materiais SET temperado = true, espessura_mm = 10 WHERE id = ?", vidro10);
        vincular(vidroId, bh);
        vincular(vidro10, outro);
        long id = aprovado(itemV1(), itemAvulso(), item(vidro10, "100.0", "100.0", 1), itemComum());
        JsonNode p = projeto(id);
        assertThat(p.get("grupos")).hasSize(2);
        JsonNode primeiro = p.get("grupos").get(0);
        assertThat(primeiro.get("fornecedor").get("nome").asString()).isEqualTo("Beneficiadora Alfa");
        assertThat(primeiro.get("fornecedor").get("whatsapp").isNull()).isTrue();
        assertThat(primeiro.get("pecas")).hasSize(1);
        assertThat(primeiro.get("areaTotalM2").asString()).isEqualTo("1.00");
        JsonNode segundo = p.get("grupos").get(1);
        assertThat(segundo.get("fornecedor").get("nome").asString()).isEqualTo("Vidros BH Têmpera");
        assertThat(segundo.get("fornecedor").get("whatsapp").asString()).isEqualTo("(31) 90000-0000");
        assertThat(segundo.get("pecas")).hasSize(2);
        assertThat(segundo.get("areaTotalM2").asString()).isEqualTo("3.65");
        assertThat(p.get("areaTotalM2").asString()).isEqualTo("4.65");
    }

    @Test
    void itemSemFornecedorFicaNoGrupoSemFornecedorPorUltimo() throws Exception {
        garantirFornecedores();
        long bh = fornecedor("Vidros BH Têmpera", "(31) 90000-0000");
        long vidro10 = cadastrarMaterial("Temperado verde 10mm", "VIDRO", "M2", "450.00");
        jdbc.update("UPDATE materiais SET temperado = true, espessura_mm = 10 WHERE id = ?", vidro10);
        vincular(vidro10, bh);
        long id = aprovado(itemAvulso(), item(vidro10, "100.0", "100.0", 1));
        JsonNode p = projeto(id);
        assertThat(p.get("grupos")).hasSize(2);
        assertThat(p.get("grupos").get(0).get("fornecedor").get("id").asLong()).isEqualTo(bh);
        assertThat(p.get("grupos").get(1).get("fornecedor").isNull()).isTrue();
        assertThat(p.get("grupos").get(1).get("areaTotalM2").asString()).isEqualTo("1.60");
    }

    @Test
    void semAsTabelasDeFornecedorTudoVaiParaSemFornecedor() throws Exception {
        long id = aprovadoPadrao();
        JsonNode p = projeto(id);
        assertThat(p.get("grupos")).hasSize(1);
        assertThat(p.get("grupos").get(0).get("fornecedor").isNull()).isTrue();
    }
}
