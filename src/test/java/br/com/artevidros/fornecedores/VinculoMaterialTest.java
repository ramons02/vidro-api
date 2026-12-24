package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-21 (T009): vínculo e desvínculo do fornecedor no material. FR-005, FR-009, CA-3. */
class VinculoMaterialTest extends FornecedorTesteBase {

    private String material(String nome, String fornecedor) {
        return "{\"nome\":\"" + nome + "\",\"categoria\":\"VIDRO\",\"unidade\":\"M2\",\"preco\":\"100.00\",\"fornecedorId\":"
                + fornecedor + "}";
    }

    @Test
    void cadastraMaterialComFornecedorEMostraONome() throws Exception {
        long f = cadastrar("Vidros Exemplo");
        MvcResult r = chamarJson(post("/api/materiais"), material("Incolor 6mm", String.valueOf(f)));
        assertThat(status(r)).isEqualTo(201);
        JsonNode m = dados(r);
        assertThat(m.get("fornecedorId").asLong()).isEqualTo(f);
        assertThat(m.get("fornecedorNome").asString()).isEqualTo("Vidros Exemplo");
        assertThat(m.get("fornecedorAtivo").asBoolean()).isTrue();
        JsonNode lista = dados(chamar(get("/api/materiais")));
        assertThat(lista.get(0).get("fornecedorNome").asString()).isEqualTo("Vidros Exemplo");
    }

    @Test
    void materialSemFornecedorTemCamposNulos() throws Exception {
        JsonNode m = dados(chamarJson(post("/api/materiais"), material("Incolor 4mm", "null")));
        assertThat(m.get("fornecedorId").isNull()).isTrue();
        assertThat(m.get("fornecedorNome").isNull()).isTrue();
        assertThat(m.get("fornecedorAtivo").isNull()).isTrue();
    }

    @Test
    void editaParaVincularEDesvincular() throws Exception {
        long f = cadastrar("Vidros Exemplo");
        long id = dados(chamarJson(post("/api/materiais"), material("Incolor 8mm", "null"))).get("id").asLong();
        assertThat(status(chamarJson(put("/api/materiais/" + id), material("Incolor 8mm", String.valueOf(f)))))
                .isEqualTo(200);
        assertThat(dados(chamar(get("/api/materiais/" + id))).get("fornecedorId").asLong()).isEqualTo(f);
        MvcResult sem = chamarJson(put("/api/materiais/" + id), material("Incolor 8mm", "null"));
        assertThat(dados(sem).get("fornecedorId").isNull()).isTrue();
        assertThat(jdbc.queryForObject("SELECT fornecedor_id FROM materiais WHERE id = ?", Long.class, id)).isNull();
    }

    @Test
    void fornecedorInexistenteRecebe422() throws Exception {
        MvcResult r = chamarJson(post("/api/materiais"), material("Incolor 10mm", "999999"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(mensagem(r)).isEqualTo("Fornecedor não encontrado.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isZero();
    }

    @Test
    void fornecedorInativoNaoPodeSerNovoVinculoMasOAntigoPermanece() throws Exception {
        long f = cadastrar("Vidros Exemplo");
        long outro = cadastrar("Outro Fornecedor");
        long id = dados(chamarJson(post("/api/materiais"), material("Incolor 5mm", String.valueOf(f)))).get("id").asLong();
        chamar(patch("/api/fornecedores/" + f + "/inativar"));
        chamar(patch("/api/fornecedores/" + outro + "/inativar"));

        MvcResult novo = chamarJson(post("/api/materiais"), material("Incolor 3mm", String.valueOf(f)));
        assertThat(status(novo)).isEqualTo(422);
        assertThat(mensagem(novo)).isEqualTo("Fornecedor inativo não pode ser vinculado.");
        MvcResult troca = chamarJson(put("/api/materiais/" + id), material("Incolor 5mm", String.valueOf(outro)));
        assertThat(status(troca)).isEqualTo(422);

        // manter o mesmo vínculo antigo continua permitido e o material mostra o fornecedor como inativo
        MvcResult mantem = chamarJson(put("/api/materiais/" + id), material("Incolor 5mm", String.valueOf(f)));
        assertThat(status(mantem)).isEqualTo(200);
        assertThat(dados(mantem).get("fornecedorNome").asString()).isEqualTo("Vidros Exemplo");
        assertThat(dados(mantem).get("fornecedorAtivo").asBoolean()).isFalse();
    }

    @Test
    void bancoNaoAceitaFornecedorInexistenteNoMaterial() throws Exception {
        long id = dados(chamarJson(post("/api/materiais"), material("Incolor 12mm", "null"))).get("id").asLong();
        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> jdbc.update("UPDATE materiais SET fornecedor_id = 999999 WHERE id = ?", id))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}
