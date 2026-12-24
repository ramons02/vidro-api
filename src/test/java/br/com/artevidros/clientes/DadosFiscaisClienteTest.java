package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-30 (T006): dados fiscais do cliente, cifrados no banco, fora da lista e dos registros. FR-001 a FR-004, SC-003. */
@ExtendWith(OutputCaptureExtension.class)
class DadosFiscaisClienteTest extends ClienteTesteBase {
    private static final String CNPJ = "12ABC34501DE35";
    private static final String CPF = "52998224725";

    private MvcResult busca(String termo) throws Exception {
        return chamarJson(post("/api/clientes/busca"), "{\"termo\":\"" + termo + "\"}");
    }

    private String documento(long id) throws Exception {
        MvcResult r = chamar(get("/api/clientes/" + id + "/documento"));
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        return corpo(r).get("dados").get("documento").asString();
    }

    private static String completo(String doc) {
        return "{\"nome\":\"Empresa Sigilosa\",\"endereco\":\"Rua Secreta\",\"cidade\":\"Belo Horizonte\",\"documento\":\"" + doc
                + "\",\"numero\":\"123-A\",\"bairro\":\"Bairro Secreto\",\"uf\":\"mg\",\"cep\":\"30.123-456\"}";
    }

    @Test
    void cadastraComDocumentoEEnderecoCompletoEDevolveNoDetalhe() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"), completo("12.abc.345/01de-35"));
        assertThat(status(r)).isEqualTo(201);
        long id = corpo(r).get("dados").get("id").asLong();
        JsonNode d = corpo(chamar(get("/api/clientes/" + id))).get("dados");
        assertThat(d.has("documento")).isFalse();
        assertThat(d.get("documentoMascarado").asString()).isEqualTo("**.ABC.345/****-35");
        assertThat(documento(id)).isEqualTo(CNPJ);
        assertThat(d.get("tipoDocumento").asString()).isEqualTo("CNPJ");
        assertThat(d.get("numero").asString()).isEqualTo("123-A");
        assertThat(d.get("bairro").asString()).isEqualTo("Bairro Secreto");
        assertThat(d.get("uf").asString()).isEqualTo("MG");
        assertThat(d.get("cep").asString()).isEqualTo("30123456");
        assertThat(d.get("endereco").asString()).isEqualTo("Rua Secreta");
    }

    @Test
    void listaTrazSoOTipoDoDocumento() throws Exception {
        chamarJson(post("/api/clientes"), completo(CPF));
        chamarJson(post("/api/clientes"), "{\"nome\":\"Sem Documento\"}");
        for (String url : new String[] {"/api/clientes", "POST", "/api/clientes?inativos=true"}) {
            JsonNode lista = corpo("POST".equals(url) ? chamarJson(post("/api/clientes/busca"), "{\"termo\":\"e\"}")
                    : chamar(get(url))).get("dados");
            assertThat(lista.size()).as(url).isEqualTo(2);
            for (JsonNode c : lista) {
                assertThat(c.has("documento") && !c.get("documento").isNull()).as(url).isFalse();
                assertThat(c.has("cep") && !c.get("cep").isNull()).isFalse();
                assertThat(c.has("bairro") && !c.get("bairro").isNull()).isFalse();
                assertThat(c.has("numero") && !c.get("numero").isNull()).isFalse();
            }
            assertThat(lista.toString()).doesNotContain(CPF);
            assertThat(lista.toString()).contains("\"tipoDocumento\":\"CPF\"");
        }
    }

    @Test
    void documentoInvalidoRecebe400PorCampoENadaEGravado() throws Exception {
        for (String ruim : new String[] {"52998224726", "11111111111", "123", "12ABC34501DE36", "abc"}) {
            MvcResult r = chamarJson(post("/api/clientes"), completo(ruim));
            assertThat(status(r)).as(ruim).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("CPF ou CNPJ inválido.");
            assertThat(corpo(r).get("erros").get(0).get("campo").asString()).isEqualTo("documento");
            assertThat(r.getResponse().getContentAsString()).doesNotContain(ruim.length() > 4 ? ruim : "\u0000");
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isZero();
    }

    @Test
    void ufCepNumeroEBairroSaoValidados() throws Exception {
        MvcResult r = chamarJson(post("/api/clientes"),
                "{\"nome\":\"A\",\"uf\":\"XX\",\"cep\":\"123\",\"numero\":\"12345678901\",\"bairro\":\"" + "b".repeat(81) + "\"}");
        assertThat(status(r)).isEqualTo(400);
        String erros = corpo(r).get("erros").toString();
        assertThat(erros).contains("Informe uma UF válida.", "O CEP deve ter 8 números.", "\"campo\":\"numero\"", "\"campo\":\"bairro\"");
    }

    @Test
    void clienteAntigoSemOsCamposContinuaValidoEEditavel() throws Exception {
        jdbc.update("INSERT INTO clientes (nome_cif, telefone_cif, endereco_cif, cidade) VALUES (?, ?, ?, 'BH')",
                cif("Antigo"), cif("31988221010"), cif("Rua A"));
        long id = jdbc.queryForObject("SELECT id FROM clientes", Long.class);
        JsonNode d = corpo(chamar(get("/api/clientes/" + id))).get("dados");
        assertThat(d.has("documentoMascarado")).isFalse();
        assertThat(documento(id)).isEmpty();
        assertThat(d.get("tipoDocumento").isNull()).isTrue();
        assertThat(status(chamarJson(put("/api/clientes/" + id), "{\"nome\":\"Antigo Editado\"}"))).isEqualTo(200);
    }

    @Test
    void campoAusenteNoPutMantemETextoVazioApaga() throws Exception {
        long id = corpo(chamarJson(post("/api/clientes"), completo(CPF))).get("dados").get("id").asLong();
        assertThat(status(chamarJson(put("/api/clientes/" + id), "{\"nome\":\"Novo Nome\"}"))).isEqualTo(200);
        JsonNode mantido = corpo(chamar(get("/api/clientes/" + id))).get("dados");
        assertThat(documento(id)).isEqualTo(CPF);
        assertThat(mantido.get("cep").asString()).isEqualTo("30123456");
        assertThat(status(chamarJson(put("/api/clientes/" + id), "{\"nome\":\"Novo Nome\",\"documento\":\"\",\"cep\":\"\"}")))
                .isEqualTo(200);
        JsonNode apagado = corpo(chamar(get("/api/clientes/" + id))).get("dados");
        assertThat(documento(id)).isEmpty();
        assertThat(apagado.get("cep").isNull()).isTrue();
        assertThat(apagado.get("bairro").asString()).isEqualTo("Bairro Secreto");
        assertThat(jdbc.queryForObject("SELECT documento_idx FROM clientes WHERE id = ?", String.class, id)).isNull();
    }

    @Test
    void bancoGuardaSoTextoCifradoEIndiceCego() throws Exception {
        long id = corpo(chamarJson(post("/api/clientes"), completo(CPF))).get("dados").get("id").asLong();
        Map<String, Object> linha = jdbc.queryForMap("SELECT documento, documento_idx, numero, bairro, cep FROM clientes WHERE id = ?", id);
        assertThat(linha.get("documento").toString()).doesNotContain(CPF).startsWith("k");
        assertThat(linha.get("numero").toString()).doesNotContain("123-A");
        assertThat(linha.get("bairro").toString()).doesNotContain("Secreto");
        assertThat(linha.get("cep").toString()).doesNotContain("30123456");
        assertThat(linha.get("documento_idx").toString().trim()).hasSize(64).doesNotContain(CPF);
    }

    @Test
    void buscaPorDocumentoUsaOIndiceCegoComOuSemPontuacao() throws Exception {
        chamarJson(post("/api/clientes"), completo(CPF));
        chamarJson(post("/api/clientes"), "{\"nome\":\"Outro\",\"documento\":\"11144477735\"}");
        assertThat(corpo(busca("529.982.247-25")).get("dados").size()).isEqualTo(1);
        assertThat(corpo(busca(CPF)).get("dados").get(0).get("nome").asString())
                .isEqualTo("Empresa Sigilosa");
        assertThat(corpo(busca("52998224700")).get("dados").size()).isZero();
    }

    @Test
    void mesmoDocumentoEmDoisClientesEAceito() throws Exception {
        assertThat(status(chamarJson(post("/api/clientes"), completo(CPF)))).isEqualTo(201);
        assertThat(status(chamarJson(post("/api/clientes"), completo(CPF).replace("Sigilosa", "Gemea")))).isEqualTo(201);
    }

    @Test
    void documentoEEnderecoNuncaApareceNosRegistros(CapturedOutput saida) throws Exception {
        long id = corpo(chamarJson(post("/api/clientes"), completo(CPF))).get("dados").get("id").asLong();
        chamarJson(post("/api/clientes"), completo("52998224726"));
        chamarJson(put("/api/clientes/" + id), completo(CNPJ));
        chamar(get("/api/clientes/" + id));
        busca(CPF);
        assertThat(saida.getAll()).doesNotContain(CPF, CNPJ, "Sigilosa", "Bairro Secreto", "30123456", "30.123-456", "123-A",
                "Rua Secreta");
    }
}
