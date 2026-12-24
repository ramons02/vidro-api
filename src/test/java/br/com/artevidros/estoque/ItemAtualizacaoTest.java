package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-25 (T012): alterar mínimo, inativar e reativar. FR-009. */
class ItemAtualizacaoTest extends EstoqueTesteBase {

    @Test
    void alteraOMinimoSemMexerNaQuantidade() throws Exception {
        long id = item(ferragem("Roldana"), "2");
        entrada(id, "4");
        MvcResult r = chamarJson(put("/api/estoque/" + id), "{\"quantidadeMinima\":8}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(mensagem(r)).isEqualTo("Item atualizado.");
        assertThat(dados(r).get("quantidadeMinima").decimalValue()).isEqualByComparingTo("8");
        assertThat(dados(r).get("baixo").asBoolean()).isTrue();
        assertThat(saldo(id)).isEqualByComparingTo("4");
    }

    @Test
    void minimoInvalidoRecebe400EInexistenteRecebe404() throws Exception {
        long id = item(ferragem("Roldana"), "2");
        assertThat(status(chamarJson(put("/api/estoque/" + id), "{\"quantidadeMinima\":-2}"))).isEqualTo(400);
        assertThat(status(chamarJson(put("/api/estoque/" + id), "{\"quantidadeMinima\":1.5}"))).isEqualTo(400);
        assertThat(status(chamarJson(put("/api/estoque/999999"), "{\"quantidadeMinima\":1}"))).isEqualTo(404);
    }

    @Test
    void inativarEReativarPreservaMovimentosESaldo() throws Exception {
        long id = item(ferragem("Roldana"), "2");
        entrada(id, "4");
        assertThat(status(chamar(patch("/api/estoque/" + id + "/toggle-status")))).isEqualTo(200);
        assertThat(dados(chamar(get("/api/estoque")))).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos", Integer.class)).isEqualTo(1);
        chamar(patch("/api/estoque/" + id + "/toggle-status"));
        assertThat(dados(chamar(get("/api/estoque"))).get(0).get("quantidade").decimalValue()).isEqualByComparingTo("4");
    }
}
