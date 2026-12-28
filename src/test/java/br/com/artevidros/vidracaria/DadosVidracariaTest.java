package br.com.artevidros.vidracaria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-30 (T009): GET e PUT de /api/vidracaria, registro único, obrigatórios, cifra e acesso. FR-005, FR-012, CA-4, CA-5. */
@ExtendWith(OutputCaptureExtension.class)
class DadosVidracariaTest extends AdminIntegracaoBase {
    private static final String OK = "{\"nome\":\"Vidraçaria Exemplo\",\"cnpj\":\"11.222.333/0001-81\",\"logradouro\":\"Rua das Flores\","
            + "\"numero\":\"100\",\"bairro\":\"Centro\",\"cidade\":\"Belo Horizonte\",\"uf\":\"MG\",\"cep\":\"30123-456\","
            + "\"telefone\":\"(31) 3333-4444\",\"email\":\"Contato@Exemplo.com.br\"}";

    @BeforeEach
    void limpar() {
        jdbc.update("DELETE FROM dados_vidracaria");
    }

    @Test
    void semDadosOGetDevolveNulo() throws Exception {
        MvcResult r = chamar(get("/api/vidracaria"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Dados da vidraçaria.");
        assertThat(corpo(r).get("dados").isNull()).isTrue();
    }

    @Test
    void salvaELeNormalizado() throws Exception {
        MvcResult r = chamarJson(put("/api/vidracaria"), OK);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Dados salvos.");
        JsonNode d = corpo(chamar(get("/api/vidracaria"))).get("dados");
        assertThat(d.get("nome").asString()).isEqualTo("Vidraçaria Exemplo");
        assertThat(d.get("cnpj").asString()).isEqualTo("11222333000181");
        assertThat(d.get("cep").asString()).isEqualTo("30123456");
        assertThat(d.get("telefone").asString()).isEqualTo("3133334444");
        assertThat(d.get("email").asString()).isEqualTo("contato@exemplo.com.br");
    }

    @Test
    void registroUnicoEAlteracaoSubstitui() throws Exception {
        chamarJson(put("/api/vidracaria"), OK);
        chamarJson(put("/api/vidracaria"), OK.replace("Vidraçaria Exemplo", "Novo Nome").replace("\"numero\":\"100\"", "\"numero\":\"200\""));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM dados_vidracaria", Integer.class)).isEqualTo(1);
        JsonNode d = corpo(chamar(get("/api/vidracaria"))).get("dados");
        assertThat(d.get("nome").asString()).isEqualTo("Novo Nome");
        assertThat(d.get("numero").asString()).isEqualTo("200");
    }

    @Test
    void emailEOpcional() throws Exception {
        assertThat(status(chamarJson(put("/api/vidracaria"), OK.replaceAll(",\"email\":\"[^\"]*\"", "")))).isEqualTo(200);
        assertThat(corpo(chamar(get("/api/vidracaria"))).get("dados").get("email").isNull()).isTrue();
    }

    @Test
    void obrigatoriosEFormatosSaoValidadosPorCampo() throws Exception {
        MvcResult r = chamarJson(put("/api/vidracaria"), "{\"cnpj\":\"11222333000182\",\"uf\":\"ZZ\",\"cep\":\"1\",\"telefone\":\"1\",\"email\":\"x\"}");
        assertThat(status(r)).isEqualTo(400);
        String erros = corpo(r).get("erros").toString();
        assertThat(erros).contains("Informe o nome da vidraçaria.", "CNPJ inválido.", "Informe o logradouro.", "Informe o número.",
                "Informe o bairro.", "Informe a cidade.", "Informe uma UF válida.", "O CEP deve ter 8 números.",
                "Informe um telefone com DDD, de 10 ou 11 números.", "Informe um e-mail válido.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM dados_vidracaria", Integer.class)).isZero();
    }

    @Test
    void cnpjAlfanumericoEAceito() throws Exception {
        assertThat(status(chamarJson(put("/api/vidracaria"), OK.replace("11.222.333/0001-81", "12ABC34501DE35")))).isEqualTo(200);
    }

    @Test
    void bancoGuardaCamposPessoaisCifrados(CapturedOutput saida) throws Exception {
        chamarJson(put("/api/vidracaria"), OK);
        chamar(get("/api/vidracaria"));
        Map<String, Object> l = jdbc.queryForMap("SELECT cnpj, logradouro, numero, bairro, cep, telefone, email FROM dados_vidracaria");
        for (Object v : l.values()) {
            assertThat(v.toString()).startsWith("k").doesNotContain("11222333", "Flores", "Centro", "3333", "exemplo");
        }
        assertThat(saida.getAll()).doesNotContain("11222333", "Rua das Flores", "3333-4444", "3133334444", "exemplo.com.br", "30123");
    }

    @Test
    void soAdministradorAcessa() throws Exception {
        var sem = mvc.perform(get("/api/vidracaria")).andReturn();
        assertThat(sem.getResponse().getStatus()).isEqualTo(401);
        String restrito = tokenRestrito();
        for (var req : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[] {get("/api/vidracaria"),
                put("/api/vidracaria").contentType("application/json").content(OK)}) {
            var r = mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn();
            assertThat(r.getResponse().getStatus()).isEqualTo(403);
        }
    }

    /** HU-35 (FR-008 a FR-011): contato de privacidade opcional, curto, cifrado e sem eco do valor nos erros. */
    @Test
    void contatoDePrivacidadeEOpcionalESalvoCifrado() throws Exception {
        assertThat(status(chamarJson(put("/api/vidracaria"), OK))).isEqualTo(200);
        assertThat(corpo(chamar(get("/api/vidracaria"))).get("dados").get("contatoPrivacidade").isNull()).isTrue();
        String com = OK.replace("}", ",\"contatoPrivacidade\":\"  privacidade@exemplo.com.br  \"}");
        assertThat(status(chamarJson(put("/api/vidracaria"), com))).isEqualTo(200);
        JsonNode d = corpo(chamar(get("/api/vidracaria"))).get("dados");
        assertThat(d.get("contatoPrivacidade").asString()).isEqualTo("privacidade@exemplo.com.br");
        String guardado = jdbc.queryForObject("SELECT contato_privacidade FROM dados_vidracaria", String.class);
        assertThat(guardado).startsWith("k").doesNotContain("privacidade", "exemplo");
    }

    @Test
    void contatoDePrivacidadeLongoOuComQuebraDeLinhaEhRecusadoSemRepetirOValor() throws Exception {
        String longo = "x".repeat(121);
        MvcResult r = chamarJson(put("/api/vidracaria"), OK.replace("}", ",\"contatoPrivacidade\":\"" + longo + "\"}"));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("erros").toString()).contains("contatoPrivacidade", "no máximo 120 caracteres")
                .doesNotContain(longo);
        MvcResult q = chamarJson(put("/api/vidracaria"), OK.replace("}", ",\"contatoPrivacidade\":\"a\\nb\"}"));
        assertThat(status(q)).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM dados_vidracaria", Integer.class)).isZero();
    }
}
