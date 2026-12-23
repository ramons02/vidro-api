package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-25 (T013): histórico e imutabilidade. FR-010. */
class HistoricoTest extends EstoqueTesteBase {

    @Test
    void listaDoMaisRecenteParaOMaisAntigoComSaldoApos() throws Exception {
        long id = item(perfil("Perfil exemplo"), "0");
        movimentar(id, "ENTRADA", "10", hoje().minusDays(3).toString(), "Compra");
        movimentar(id, "SAIDA", "4", hoje().minusDays(1).toString(), null);
        movimentar(id, "ENTRADA", "1", hoje().minusDays(2).toString(), null);
        JsonNode h = dados(chamar(get("/api/estoque/" + id + "/movimentos")));
        assertThat(h).hasSize(3);
        assertThat(h.get(0).get("tipo").asString()).isEqualTo("SAIDA");
        assertThat(h.get(0).get("saldoApos").decimalValue()).as("saldo no momento do registro").isEqualByComparingTo("6");
        assertThat(h.get(0).get("dataMovimento").asString()).isEqualTo(hoje().minusDays(1).toString());
        assertThat(h.get(1).get("dataMovimento").asString()).isEqualTo(hoje().minusDays(2).toString());
        assertThat(h.get(2).get("observacao").asString()).isEqualTo("Compra");
        assertThat(h.get(2).get("quantidade").decimalValue()).isEqualByComparingTo("10");
        assertThat(h.get(2).get("criadoEm").asString()).isNotBlank();
    }

    @Test
    void mesmaDataOrdenaPeloMaisNovoPrimeiro() throws Exception {
        long id = item(ferragem("Roldana"), "0");
        entrada(id, "1");
        entrada(id, "2");
        JsonNode h = dados(chamar(get("/api/estoque/" + id + "/movimentos")));
        assertThat(h.get(0).get("saldoApos").decimalValue()).isEqualByComparingTo("3");
    }

    @Test
    void paginacao() throws Exception {
        long id = item(ferragem("Roldana"), "0");
        for (int i = 0; i < 5; i++) {
            entrada(id, "1");
        }
        JsonNode p1 = dados(chamar(get("/api/estoque/" + id + "/movimentos").param("pagina", "1").param("tamanho", "2")));
        JsonNode p3 = dados(chamar(get("/api/estoque/" + id + "/movimentos").param("pagina", "3").param("tamanho", "2")));
        assertThat(p1).hasSize(2);
        assertThat(p3).hasSize(1);
        assertThat(p1.get(0).get("saldoApos").decimalValue()).isEqualByComparingTo("5");
    }

    @Test
    void historicoDeItemInexistenteRecebe404() throws Exception {
        assertThat(status(chamar(get("/api/estoque/999999/movimentos")))).isEqualTo(404);
    }

    @Test
    void historicoDeItemInativoAindaEConsultavel() throws Exception {
        long id = item(ferragem("Roldana"), "0");
        entrada(id, "1");
        chamar(patch("/api/estoque/" + id + "/toggle-status"));
        assertThat(dados(chamar(get("/api/estoque/" + id + "/movimentos")))).hasSize(1);
    }

    @Test
    void naoHaRotaParaEditarOuApagarMovimento() throws Exception {
        long id = item(ferragem("Roldana"), "0");
        entrada(id, "1");
        long mov = jdbc.queryForObject("SELECT id FROM estoque_movimentos", Long.class);
        int d = status(chamar(delete("/api/estoque/" + id + "/movimentos/" + mov)));
        int p = status(chamarJson(put("/api/estoque/" + id + "/movimentos/" + mov), "{\"quantidade\":9}"));
        int pa = status(chamar(patch("/api/estoque/" + id + "/movimentos/" + mov)));
        assertThat(d).isIn(404, 405);
        assertThat(p).isIn(404, 405);
        assertThat(pa).isIn(404, 405);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM estoque_movimentos", Integer.class)).isEqualTo(1);
    }

    @Test
    void historicoExigeSessao() throws Exception {
        assertThat(mvc.perform(get("/api/estoque")).andReturn().getResponse().getStatus()).isEqualTo(401);
    }
}
