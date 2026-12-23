package br.com.artevidros.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import br.com.artevidros.business.estoque.EstoqueService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-25 (T010): regra "Baixo" e resumo. FR-007, CA-3. */
class BaixoResumoTest extends EstoqueTesteBase {

    @Test
    void vetoresDaRegraBaixo() {
        BigDecimal zero = BigDecimal.ZERO;
        assertThat(EstoqueService.baixo(zero, zero)).as("mínimo 0 nunca é baixo").isFalse();
        assertThat(EstoqueService.baixo(new BigDecimal("5"), zero)).isFalse();
        assertThat(EstoqueService.baixo(zero, new BigDecimal("1"))).isTrue();
        assertThat(EstoqueService.baixo(new BigDecimal("6"), new BigDecimal("6"))).as("igual é baixo").isTrue();
        assertThat(EstoqueService.baixo(new BigDecimal("6.001"), new BigDecimal("6"))).isFalse();
        assertThat(EstoqueService.baixo(new BigDecimal("5.999"), new BigDecimal("6.000"))).isTrue();
    }

    @Test
    void resumoContaItensAtivosEBaixos() throws Exception {
        long a = item(ferragem("Roldana"), "5");
        long b = item(ferragem("Fecho"), "5");
        long c = item(ferragem("Silicone"), "0");
        entrada(a, "5");
        entrada(b, "6");
        entrada(c, "1");
        JsonNode r = dados(chamar(get("/api/estoque/resumo")));
        assertThat(r.get("totalItens").asInt()).isEqualTo(3);
        assertThat(r.get("itensBaixos").asInt()).isEqualTo(1);
    }

    @Test
    void itemInativoSaiDoResumo() throws Exception {
        long a = item(ferragem("Roldana"), "5");
        chamar(patch("/api/estoque/" + a + "/toggle-status"));
        JsonNode r = dados(chamar(get("/api/estoque/resumo")));
        assertThat(r.get("totalItens").asInt()).isZero();
        assertThat(r.get("itensBaixos").asInt()).isZero();
    }

    @Test
    void itemNovoComMinimoZeroNaoEBaixo() throws Exception {
        item(ferragem("Roldana"), "0");
        assertThat(dados(chamar(get("/api/estoque/resumo"))).get("itensBaixos").asInt()).isZero();
        assertThat(dados(chamar(get("/api/estoque"))).get(0).get("baixo").asBoolean()).isFalse();
    }
}
