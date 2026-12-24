package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-05 (T006): cadastro. FR-003, FR-004, CA-3. */
class CadastrarClienteTest extends ClienteTesteBase {

    @Test
    void cadastraClienteCompletoNormalizandoOsCampos() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"),
                corpo("  Maria   Exemplo ", "(31) 98822-1010", " Maria@Exemplo.com.br ", " Rua Exemplo, 100 ", " Belo Horizonte "));
        assertThat(status(r)).isEqualTo(201);
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente cadastrado.");
        JsonNode c = corpo(r).get("dados");
        assertThat(c.get("id").asLong()).isPositive();
        assertThat(c.get("nome").asString()).isEqualTo("Maria Exemplo");
        assertThat(c.get("telefone").asString()).isEqualTo("31988221010");
        assertThat(c.get("email").asString()).isEqualTo("maria@exemplo.com.br");
        assertThat(c.get("endereco").asString()).isEqualTo("Rua Exemplo, 100");
        assertThat(c.get("cidade").asString()).isEqualTo("Belo Horizonte");
        assertThat(c.get("ativo").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("SELECT nome_idx FROM clientes WHERE id = ?", String.class, c.get("id").asLong()))
                .isEqualTo(cifradorDeTeste.indice("cliente.nome", "maria exemplo"));
    }

    @Test
    void cadastraClienteSoComONome() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"), "{\"nome\":\"Só Nome\"}");
        assertThat(status(r)).isEqualTo(201);
        JsonNode c = corpo(r).get("dados");
        assertThat(c.get("telefone").isNull()).isTrue();
        assertThat(c.get("email").isNull()).isTrue();
        assertThat(jdbc.queryForObject("SELECT nome_idx FROM clientes", String.class))
                .isEqualTo(cifradorDeTeste.indice("cliente.nome", "so nome"));
    }

    @Test
    void camposEmBrancoViramNulos() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"), corpo("Fulano", " ", " ", " ", " "));
        assertThat(status(r)).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT telefone_cif IS NULL AND email_cif IS NULL AND endereco_cif IS NULL AND cidade IS NULL FROM clientes",
                Boolean.class)).isTrue();
    }

    @Test
    void permiteNomeETelefoneRepetidos() throws Exception {
        assertThat(status(chamarJson(post("/api/clientes"), corpo("Igual", "31988221010", null, null, null)))).isEqualTo(201);
        assertThat(status(chamarJson(post("/api/clientes"), corpo("Igual", "31988221010", null, null, null)))).isEqualTo(201);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isEqualTo(2);
    }

    @Test
    void aceitaOsLimitesDeTamanho() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"),
                corpo("n".repeat(120), "3133221010", null, "e".repeat(200), "c".repeat(80)));
        assertThat(status(r)).isEqualTo(201);
    }
}
