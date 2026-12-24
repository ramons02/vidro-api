package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-21 (T008): nome único sem diferenciar caixa nem espaços. FR-004. */
class FornecedorNomeUnicoTest extends FornecedorTesteBase {

    @Test
    void cadastroRepetidoRecebe422() throws Exception {
        cadastrar("Vidros Exemplo");
        for (String repetido : new String[] {"vidros exemplo", "  VIDROS EXEMPLO  ", "Vidros Exemplo"}) {
            MvcResult r = cadastrarBruto(corpo(repetido));
            assertThat(status(r)).isEqualTo(422);
            assertThat(mensagem(r)).isEqualTo("Já existe um fornecedor com este nome.");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM fornecedores", Integer.class)).isEqualTo(1);
    }

    @Test
    void edicaoParaNomeDeOutroRecebe422() throws Exception {
        cadastrar("Alfa");
        long beta = cadastrar("Beta");
        MvcResult r = chamarJson(put("/api/fornecedores/" + beta), corpo("ALFA"));
        assertThat(status(r)).isEqualTo(422);
        assertThat(mensagem(r)).isEqualTo("Já existe um fornecedor com este nome.");
    }

    @Test
    void indiceDoBancoTambemBloqueia() throws Exception {
        cadastrar("Alfa");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO fornecedores (nome, telefone_cif) VALUES (' alfa ', ?)", cif("3133334444")))
                .isInstanceOf(org.springframework.dao.DuplicateKeyException.class);
    }

    @Test
    void nomeDeFornecedorInativoPodeSerReutilizado() throws Exception {
        long id = cadastrar("Alfa");
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/fornecedores/" + id + "/inativar"));
        assertThat(status(cadastrarBruto(corpo("Alfa")))).isEqualTo(201);
    }
}
