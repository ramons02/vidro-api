package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-27 (T016): editar o modelo ou o cadastro depois não altera contratos já gerados. FR-010, SC-005. */
class ContratoSnapshotTest extends DocumentosTesteBase {

    @Test
    void editarOModeloNaoAlteraContratoGerado() throws Exception {
        long id = gerarContrato("").get("id").asLong();
        String antes = jdbc.queryForObject("SELECT texto_cif FROM contratos WHERE id = ?", String.class, id);
        salvarModeloBruto("Texto totalmente novo {{valor}}");
        assertThat(jdbc.queryForObject("SELECT texto_cif FROM contratos WHERE id = ?", String.class, id)).isEqualTo(antes);
        String pdfAntes = textoDoPdf(pdfContratoBruto(id).getResponse().getContentAsByteArray());
        assertThat(pdfAntes).contains("Objeto: Box de banheiro").doesNotContain("totalmente novo");
        JsonNode novo = gerarContrato("");
        assertThat(novo.get("texto").asString()).startsWith("Texto totalmente novo");
        assertThat(jdbc.queryForObject("SELECT texto_cif FROM contratos WHERE id = ?", String.class, id)).isEqualTo(antes);
    }

    @Test
    void mudarClienteEValorDepoisNaoAlteraOContrato() throws Exception {
        long id = gerarContrato("").get("id").asLong();
        jdbc.update("UPDATE clientes SET nome_cif = ? WHERE id = ?", cif("Outro Nome"), clienteId);
        jdbc.update("UPDATE orcamentos SET valor_total = 1.00 WHERE id = ?", orcamentoId);
        JsonNode c = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/contratos/orcamento/" + orcamentoId)))
                .get("dados");
        assertThat(c.get("id").asLong()).isEqualTo(id);
        assertThat(c.get("contratante").asString()).isEqualTo("Maria Fernandes");
        assertThat(c.get("valorTotal").decimalValue()).isEqualByComparingTo("4600.00");
    }
}
