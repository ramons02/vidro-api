package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;

/** HU-21 (T015): a lista de 100 fornecedores abre rápido e sem consulta por linha. SC-005. */
class FornecedorListaDesempenhoTest extends FornecedorTesteBase {

    @Test
    void listaCom100FornecedoresResponde() throws Exception {
        for (int i = 0; i < 100; i++) {
            jdbc.update("INSERT INTO fornecedores (nome, telefone_cif, prazo_medio_dias) VALUES (?, ?, ?)",
                    "Fornecedor " + String.format("%03d", i), cif("3133334444"), i % 30);
        }
        jdbc.update("INSERT INTO fornecedor_categorias (fornecedor_id, categoria) SELECT id, 'VIDRO' FROM fornecedores");
        chamar(get("/api/fornecedores"));
        long inicio = System.nanoTime();
        var r = chamar(get("/api/fornecedores"));
        long ms = (System.nanoTime() - inicio) / 1_000_000;
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados")).hasSize(100);
        assertThat(corpo(r).get("dados").get(0).get("nome").asString()).isEqualTo("Fornecedor 000");
        assertThat(ms).as("tempo da lista em ms").isLessThan(2000);
    }
}
