package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-21 (T010): remoção sem uso (lógica) e em uso por material (409 com podeInativar). FR-006, FR-007, CA-4, SC-002. */
class FornecedorRemocaoTest extends FornecedorTesteBase {

    @Test
    void semUsoERemovidoLogicamenteESaiDaLista() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        MvcResult r = chamar(delete("/api/fornecedores/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(mensagem(r)).isEqualTo("Fornecedor removido.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM fornecedores WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(dados(chamar(get("/api/fornecedores")))).isEmpty();
        assertThat(dados(chamar(get("/api/fornecedores").param("incluirInativos", "true")))).hasSize(1);
    }

    @Test
    void emUsoPorMaterialAtivoRecebe409EOfereceInativar() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        materialVidro("Incolor 6mm", id);
        materialVidro("Incolor 8mm", id);
        assertThat(dados(chamar(get("/api/fornecedores/" + id))).get("emUso").asBoolean()).isTrue();
        MvcResult r = chamar(delete("/api/fornecedores/" + id));
        assertThat(status(r)).isEqualTo(409);
        assertThat(mensagem(r)).isEqualTo("Fornecedor em uso. Deseja inativá-lo?");
        assertThat(dados(r).get("podeInativar").asBoolean()).isTrue();
        assertThat(dados(r).get("usos").asInt()).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT ativo FROM fornecedores WHERE id = ?", Boolean.class, id)).isTrue();
    }

    @Test
    void materialInativoNaoContaComoUso() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        long material = materialVidro("Incolor 6mm", id);
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/materiais/" + material + "/inativar"));
        assertThat(status(chamar(delete("/api/fornecedores/" + id)))).isEqualTo(200);
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        assertThat(status(chamar(delete("/api/fornecedores/999999")))).isEqualTo(404);
    }

    @Test
    void rotaGenericaDeAlternarSituacaoSegueAsMesmasRegras() throws Exception {
        long a = cadastrar("Alfa");
        chamar(patch("/api/fornecedores/" + a + "/toggle-status"));
        assertThat(jdbc.queryForObject("SELECT ativo FROM fornecedores WHERE id = ?", Boolean.class, a)).isFalse();
        cadastrar("Alfa");
        MvcResult conflito = chamar(patch("/api/fornecedores/" + a + "/toggle-status"));
        assertThat(status(conflito)).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT ativo FROM fornecedores WHERE id = ?", Boolean.class, a)).isFalse();
    }
}
