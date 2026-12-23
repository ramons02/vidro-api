package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-25 (T009): listagem, busca e filtro de baixos. FR-001, FR-002, CA-1. */
class ListagemEstoqueTest extends EstoqueTesteBase {

    @Test
    void listaComNomeUnidadeFornecedorQuantidadeEMinimoOrdenadaPorNome() throws Exception {
        long f = dados(chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/fornecedores"),
                "{\"nome\":\"Fornecedor Exemplo\",\"telefone\":\"(31) 3333-4444\",\"categorias\":[\"VIDRO\"],\"prazoMedioDias\":5}"))
                .get("id").asLong();
        long m = dados(chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/materiais"),
                "{\"nome\":\"Vidro incolor\",\"categoria\":\"VIDRO\",\"unidade\":\"M2\",\"preco\":\"10.00\",\"fornecedorId\":" + f + "}"))
                .get("id").asLong();
        long i1 = item(m, "2.5");
        entrada(i1, "4");
        item(perfil("Barra exemplo"), "6");

        JsonNode lista = dados(chamar(get("/api/estoque")));
        assertThat(lista).hasSize(2);
        assertThat(lista.get(0).get("nome").asString()).isEqualTo("Barra exemplo");
        assertThat(lista.get(0).get("fornecedorNome").isNull()).isTrue();
        JsonNode v = lista.get(1);
        assertThat(v.get("id").asLong()).isEqualTo(i1);
        assertThat(v.get("materialId").asLong()).isEqualTo(m);
        assertThat(v.get("unidade").asString()).isEqualTo("m²");
        assertThat(v.get("fornecedorNome").asString()).isEqualTo("Fornecedor Exemplo");
        assertThat(v.get("quantidade").decimalValue()).isEqualByComparingTo("4");
        assertThat(v.get("quantidadeMinima").decimalValue()).isEqualByComparingTo("2.5");
        assertThat(v.get("baixo").asBoolean()).isFalse();
        assertThat(v.get("ativo").asBoolean()).isTrue();
    }

    @Test
    void buscaPorParteDoNomeSemDiferenciarCaixa() throws Exception {
        item(vidro("Vidro Incolor"), "0");
        item(vidro("Vidro Fumê"), "0");
        item(ferragem("Roldana"), "0");
        assertThat(dados(chamar(get("/api/estoque").param("busca", "vidro")))).hasSize(2);
        assertThat(dados(chamar(get("/api/estoque").param("busca", "ROLD")))).hasSize(1);
        assertThat(dados(chamar(get("/api/estoque").param("busca", "%")))).isEmpty();
    }

    @Test
    void filtroSomenteBaixos() throws Exception {
        long a = item(ferragem("Roldana"), "5");
        long b = item(ferragem("Fecho"), "5");
        entrada(a, "2");
        entrada(b, "9");
        JsonNode lista = dados(chamar(get("/api/estoque").param("somenteBaixos", "true")));
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).get("nome").asString()).isEqualTo("Roldana");
        assertThat(dados(chamar(get("/api/estoque").param("somenteBaixos", "false")))).hasSize(2);
    }

    @Test
    void inativosFicamForaDaListaPorPadrao() throws Exception {
        long a = item(ferragem("Roldana"), "0");
        item(ferragem("Fecho"), "0");
        chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/estoque/" + a + "/toggle-status"));
        assertThat(dados(chamar(get("/api/estoque")))).hasSize(1);
        JsonNode todos = dados(chamar(get("/api/estoque").param("inativos", "true")));
        assertThat(todos).hasSize(2);
        assertThat(dados(chamar(get("/api/estoque").param("inativos", "true").param("busca", "rold")))).hasSize(1);
    }

    @Test
    void listaVaziaTemMensagemEDadosVazios() throws Exception {
        var r = chamar(get("/api/estoque"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(dados(r)).isEmpty();
    }
}
