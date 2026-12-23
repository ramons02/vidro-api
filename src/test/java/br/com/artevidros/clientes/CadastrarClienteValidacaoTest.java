package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-05 (T007): validações sem eco do valor digitado. FR-004, FR-014, CA-3. */
class CadastrarClienteValidacaoTest extends ClienteTesteBase {

    private void recusa(String corpoJson, String campo, String mensagem) throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"), corpoJson);
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(mensagem);
        JsonNode erros = corpo(r).get("erros");
        assertThat(erros.get(0).get("campo").asString()).isEqualTo(campo);
        assertThat(erros.get(0).get("mensagem").asString()).isEqualTo(mensagem);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isZero();
    }

    @Test
    void nomeVazioOuSoEspacos() throws Exception {
        recusa("{\"nome\":\"   \"}", "nome", "Informe o nome do cliente.");
        recusa("{}", "nome", "Informe o nome do cliente.");
    }

    @Test
    void nomeComMaisDe120Caracteres() throws Exception {
        recusa("{\"nome\":\"" + "n".repeat(121) + "\"}", "nome", "O nome deve ter no máximo 120 caracteres.");
    }

    @Test
    void telefoneForaDe10Ou11Digitos() throws Exception {
        String msg = "Informe um telefone com DDD, de 10 ou 11 números.";
        recusa("{\"nome\":\"A\",\"telefone\":\"988221010\"}", "telefone", msg);
        recusa("{\"nome\":\"A\",\"telefone\":\"319882210101\"}", "telefone", msg);
        recusa("{\"nome\":\"A\",\"telefone\":\"abc\"}", "telefone", msg);
    }

    @Test
    void emailInvalido() throws Exception {
        recusa("{\"nome\":\"A\",\"email\":\"sem-arroba\"}", "email", "Informe um e-mail válido.");
        recusa("{\"nome\":\"A\",\"email\":\"" + "e".repeat(250) + "@x.com\"}", "email", "Informe um e-mail válido.");
    }

    @Test
    void enderecoECidadeLongos() throws Exception {
        recusa("{\"nome\":\"A\",\"endereco\":\"" + "e".repeat(201) + "\"}", "endereco",
                "O endereço deve ter no máximo 200 caracteres.");
        recusa("{\"nome\":\"A\",\"cidade\":\"" + "c".repeat(81) + "\"}", "cidade",
                "A cidade deve ter no máximo 80 caracteres.");
    }

    @Test
    void idLocalPrecisaSerUuid() throws Exception {
        recusa("{\"nome\":\"A\",\"idLocal\":\"nao-e-uuid\"}", "idLocal", "Identificador local inválido.");
    }

    @Test
    void erroNuncaRepeteOValorDigitado() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"), "{\"nome\":\"Fulano Sigiloso\",\"telefone\":\"123\",\"email\":\"sigiloso\"}");
        assertThat(status(r)).isEqualTo(400);
        String bruto = r.getResponse().getContentAsString();
        assertThat(bruto).doesNotContain("Sigiloso", "sigiloso", "\"123\"");
        assertThat(corpo(r).get("erros")).hasSize(2);
    }

    @Test
    void edicaoTemAsMesmasValidacoes() throws Exception {
        long id = cadastrar("Maria", null, null).get("id").asLong();
        MvcResult r = chamarJson(put("/api/clientes/" + id), "{\"nome\":\" \"}");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe o nome do cliente.");
    }
}
