package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-13 (T016): depois do envio, preço de material não altera proposta nem PDF. FR-004, SC-005. */
class PropostaCongeladaTest extends PropostaTesteBase {

    @Test
    void mudarPrecoDoMaterialNaoAlteraAPropostaNemOPdf() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        byte[] pdfAntes = Files.readAllBytes(arquivoDoPdf(id));
        JsonNode antes = corpo(propostaBruta(id)).get("dados");
        jdbc.update("UPDATE materiais SET preco = 999.00 WHERE id = ?", vidroId);
        jdbc.update("UPDATE linhas_aluminio SET preco_metro = 99.00 WHERE id = ?", suprema);
        JsonNode depois = corpo(propostaBruta(id)).get("dados");
        assertThat(depois).isEqualTo(antes);
        assertThat(depois.get("valorTotal").asString()).isEqualTo("2915.66");
        byte[] pdf = pdfBruto(id).getResponse().getContentAsByteArray();
        assertThat(pdf).isEqualTo(pdfAntes);
        assertThat(textoDoPdf(pdf)).contains("R$ 2.915,66");
    }

    @Test
    void renomearOClienteDepoisDoEnvioNaoMudaOArquivoGravado() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        byte[] pdfAntes = Files.readAllBytes(arquivoDoPdf(id));
        jdbc.update("UPDATE clientes SET nome = 'Outro Nome' WHERE id = ?", clienteId);
        assertThat(pdfBruto(id).getResponse().getContentAsByteArray()).isEqualTo(pdfAntes);
    }
}
