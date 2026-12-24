package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-21 (T011): inativar, reativar, filtro incluirInativos e conflito de nome ao reativar. FR-008, FR-009, CA-4. */
class FornecedorInativacaoTest extends FornecedorTesteBase {

    @Test
    void inativaEReativaComFiltroDeInativos() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        materialVidro("Incolor 6mm", id);
        MvcResult i = chamar(patch("/api/fornecedores/" + id + "/inativar"));
        assertThat(status(i)).isEqualTo(200);
        assertThat(mensagem(i)).isEqualTo("Fornecedor inativado.");
        assertThat(dados(i).get("ativo").asBoolean()).isFalse();
        assertThat(dados(chamar(get("/api/fornecedores")))).isEmpty();
        assertThat(dados(chamar(get("/api/fornecedores").param("incluirInativos", "true")))).hasSize(1);
        assertThat(dados(chamar(get("/api/fornecedores").param("inativos", "true")))).hasSize(1);

        MvcResult r = chamar(patch("/api/fornecedores/" + id + "/reativar"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(mensagem(r)).isEqualTo("Fornecedor reativado.");
        assertThat(dados(chamar(get("/api/fornecedores")))).hasSize(1);
    }

    @Test
    void inativarEIdempotente() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        assertThat(status(chamar(patch("/api/fornecedores/" + id + "/inativar")))).isEqualTo(200);
        assertThat(status(chamar(patch("/api/fornecedores/" + id + "/inativar")))).isEqualTo(200);
        assertThat(status(chamar(patch("/api/fornecedores/" + id + "/reativar")))).isEqualTo(200);
        assertThat(status(chamar(patch("/api/fornecedores/" + id + "/reativar")))).isEqualTo(200);
    }

    @Test
    void reativarComNomeJaUsadoPorOutroAtivoRecebe422() throws Exception {
        long antigo = cadastrar("Vidros Exemplo");
        chamar(patch("/api/fornecedores/" + antigo + "/inativar"));
        cadastrar("vidros exemplo");
        MvcResult r = chamar(patch("/api/fornecedores/" + antigo + "/reativar"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(mensagem(r)).isEqualTo("Já existe um fornecedor ativo com este nome.");
        assertThat(jdbc.queryForObject("SELECT ativo FROM fornecedores WHERE id = ?", Boolean.class, antigo)).isFalse();
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        assertThat(status(chamar(patch("/api/fornecedores/999999/inativar")))).isEqualTo(404);
        assertThat(status(chamar(patch("/api/fornecedores/999999/reativar")))).isEqualTo(404);
    }
}
