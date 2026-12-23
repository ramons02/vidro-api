package br.com.artevidros.cores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-12 (T016): cores de alumínio, somente leitura e só do Administrador. FR-012, FR-015. */
class CorAluminioControllerTest extends AdminIntegracaoBase {

    @AfterEach
    void restaurar() {
        jdbc.update("UPDATE cores_aluminio SET ativo = true");
    }

    private List<String> nomes(JsonNode dados) {
        List<String> n = new ArrayList<>();
        dados.forEach(c -> n.add(c.get("nome").asString()));
        return n;
    }

    @Test
    void listaAsQuatroCoresIniciaisOrdenadasPorNome() throws Exception {
        MvcResult r = chamar(get("/api/cores-aluminio"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(nomes(corpo(r).get("dados"))).containsExactly("Branco", "Bronze", "Natural anodizado", "Preto");
        assertThat(corpo(r).get("dados").get(0).get("id").asLong()).isPositive();
    }

    @Test
    void listaSoCoresAtivas() throws Exception {
        jdbc.update("UPDATE cores_aluminio SET ativo = false WHERE nome = 'Bronze'");
        assertThat(nomes(corpo(chamar(get("/api/cores-aluminio"))).get("dados"))).containsExactly("Branco", "Natural anodizado", "Preto");
    }

    @Test
    void semTokenRecebe401ESessaoRestritaRecebe403() throws Exception {
        assertThat(status(mvc.perform(get("/api/cores-aluminio")).andReturn())).isEqualTo(401);
        var r = mvc.perform(get("/api/cores-aluminio").header("Authorization", "Bearer " + tokenRestrito())).andReturn();
        assertThat(status(r)).isEqualTo(403);
    }

    @Test
    void naoTemRotasDeEscrita() throws Exception {
        assertThat(status(chamar(post("/api/cores-aluminio")))).isBetween(400, 405);
        assertThat(status(chamar(put("/api/cores-aluminio/1")))).isBetween(400, 405);
        assertThat(status(chamar(delete("/api/cores-aluminio/1")))).isBetween(400, 405);
    }
}
