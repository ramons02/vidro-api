package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-05 (T009): edição, desativar e reativar. FR-008, FR-010. */
class EditarDesativarClienteTest extends ClienteTesteBase {

    @Test
    void editaOsDadosSemAlterarOIdLocal() throws Exception {
        String idLocal = UUID.randomUUID().toString();
        long id = corpo(chamarJson(post("/api/clientes"), "{\"nome\":\"Maria\",\"idLocal\":\"" + idLocal + "\"}"))
                .get("dados").get("id").asLong();
        MvcResult r = chamarJson(put("/api/clientes/" + id),
                corpo("Maria Silva", "(31) 3322-1010", "MARIA@x.com.br", "Rua Nova, 1", "Betim"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente atualizado.");
        JsonNode c = corpo(r).get("dados");
        assertThat(c.get("nome").asString()).isEqualTo("Maria Silva");
        assertThat(c.get("telefone").asString()).isEqualTo("3133221010");
        assertThat(c.get("email").asString()).isEqualTo("maria@x.com.br");
        assertThat(c.get("idLocal").asString()).isEqualTo(idLocal);
        assertThat(jdbc.queryForObject("SELECT nome_idx FROM clientes WHERE id = ?", String.class, id))
                .isEqualTo(cifradorDeTeste.indice("cliente.nome", "maria silva"));
    }

    @Test
    void editarInexistenteDevolve404() throws Exception {
        MvcResult r = chamarJson(put("/api/clientes/999999"), "{\"nome\":\"A\"}");
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente não encontrado.");
    }

    @Test
    void desativadoSomeDaListaPadraoEReativaVolta() throws Exception {
        long id = cadastrar("Maria", null, null).get("id").asLong();
        MvcResult d = chamar(post("/api/clientes/" + id + "/desativar"));
        assertThat(status(d)).isEqualTo(200);
        assertThat(corpo(d).get("mensagem").asString()).isEqualTo("Cliente desativado.");
        assertThat(corpo(d).get("dados").get("ativo").asBoolean()).isFalse();
        assertThat(corpo(chamar(get("/api/clientes"))).get("dados")).isEmpty();
        assertThat(corpo(chamar(get("/api/clientes?incluirDesativados=true"))).get("dados")).hasSize(1);
        assertThat(status(chamar(post("/api/clientes/" + id + "/desativar")))).isEqualTo(200);
        MvcResult a = chamar(post("/api/clientes/" + id + "/reativar"));
        assertThat(corpo(a).get("mensagem").asString()).isEqualTo("Cliente reativado.");
        assertThat(corpo(a).get("dados").get("ativo").asBoolean()).isTrue();
        assertThat(corpo(chamar(get("/api/clientes"))).get("dados")).hasSize(1);
    }

    @Test
    void desativarEReativarInexistenteDevolve404() throws Exception {
        assertThat(status(chamar(post("/api/clientes/999999/desativar")))).isEqualTo(404);
        assertThat(status(chamar(post("/api/clientes/999999/reativar")))).isEqualTo(404);
    }
}
