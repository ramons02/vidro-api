package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-21 (T005): cadastro com sucesso e listagem ordenada por nome. FR-001, FR-002, CA-1, CA-2. */
class FornecedorCadastroTest extends FornecedorTesteBase {

    @Test
    void cadastraComTelefoneEWhatsappSoComDigitosEFormatados() throws Exception {
        MvcResult r = cadastrarBruto(corpo("Vidros Exemplo Têmpera", "(31) 3333-4444", "31 90000-0000",
                "[\"VIDRO\",\"ALUMINIO\"]", "Têmpera e lapidação", "5"));
        assertThat(status(r)).isEqualTo(201);
        assertThat(mensagem(r)).isEqualTo("Fornecedor cadastrado.");
        JsonNode f = dados(r);
        assertThat(f.get("telefone").asString()).isEqualTo("3133334444");
        assertThat(f.get("whatsapp").asString()).isEqualTo("31900000000");
        assertThat(f.get("telefoneFormatado").asString()).isEqualTo("(31) 3333-4444");
        assertThat(f.get("whatsappFormatado").asString()).isEqualTo("(31) 90000-0000");
        assertThat(f.get("prazoMedioDias").asInt()).isEqualTo(5);
        assertThat(f.get("ativo").asBoolean()).isTrue();
        assertThat(f.get("emUso").asBoolean()).isFalse();
        assertThat(f.get("categorias")).hasSize(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM fornecedor_categorias", Integer.class)).isEqualTo(2);
    }

    @Test
    void aceitaSoWhatsappEPrazoZero() throws Exception {
        MvcResult r = cadastrarBruto(corpo("Só Zap", null, "31900000000", "[\"FERRAGEM\"]", null, "0"));
        assertThat(status(r)).isEqualTo(201);
        assertThat(dados(r).get("telefone").isNull()).isTrue();
        assertThat(dados(r).get("descricao").isNull()).isTrue();
    }

    @Test
    void listaOrdenadaPorNomeSemDiferenciarCaixa() throws Exception {
        cadastrar("zeta Vidros");
        cadastrar("Beta Alumínios");
        cadastrar("alfa Ferragens");
        JsonNode lista = corpo(chamar(get("/api/fornecedores"))).get("dados");
        assertThat(lista).hasSize(3);
        assertThat(lista.get(0).get("nome").asString()).isEqualTo("alfa Ferragens");
        assertThat(lista.get(1).get("nome").asString()).isEqualTo("Beta Alumínios");
        assertThat(lista.get(2).get("nome").asString()).isEqualTo("zeta Vidros");
    }

    @Test
    void listaVaziaTemMensagemEBuscaFiltraPorNomeECategoria() throws Exception {
        MvcResult vazia = chamar(get("/api/fornecedores"));
        assertThat(status(vazia)).isEqualTo(200);
        assertThat(mensagem(vazia)).isEqualTo("Nenhum fornecedor cadastrado.");
        cadastrarBruto(corpo("Vidros Norte", "3133334444", null, "[\"VIDRO\"]", null, "3"));
        cadastrarBruto(corpo("Ferragens Sul", "3133334445", null, "[\"FERRAGEM\"]", null, "3"));
        assertThat(dados(chamar(get("/api/fornecedores").param("busca", "norte")))).hasSize(1);
        assertThat(dados(chamar(get("/api/fornecedores").param("categoria", "FERRAGEM"))).get(0).get("nome").asString())
                .isEqualTo("Ferragens Sul");
        assertThat(status(chamar(get("/api/fornecedores").param("categoria", "XYZ")))).isEqualTo(400);
        assertThat(dados(chamar(get("/api/fornecedores").param("busca", "%")))).isEmpty();
    }

    @Test
    void buscaPorIdEIdInexistente() throws Exception {
        long id = cadastrar("Vidros Exemplo");
        assertThat(dados(chamar(get("/api/fornecedores/" + id))).get("nome").asString()).isEqualTo("Vidros Exemplo");
        MvcResult nao = chamar(get("/api/fornecedores/999999"));
        assertThat(status(nao)).isEqualTo(404);
        assertThat(mensagem(nao)).isEqualTo("Fornecedor não encontrado.");
    }
}
