package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-13 (T018): arquivo ausente é regenerado com os mesmos valores. FR-009. */
class RegenerarPdfTest extends PropostaTesteBase {

    @Test
    void arquivoAusenteERegeneradoNoPdfAutenticado() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        Path arquivo = arquivoDoPdf(id);
        Files.delete(arquivo);
        MvcResult r = pdfBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(Files.exists(arquivo)).isTrue();
        byte[] bytes = r.getResponse().getContentAsByteArray();
        assertThat(bytes).isEqualTo(Files.readAllBytes(arquivo));
        assertThat(textoDoPdf(bytes)).contains("#0001", "R$ 2.915,66", "Maria Fernandes");
        Map<String, Object> linha = jdbc.queryForMap("SELECT hash_sha256, tamanho_bytes FROM propostas_pdf WHERE orcamento_id = ?", id);
        assertThat(linha.get("hash_sha256").toString().trim()).isEqualTo(sha256(bytes));
        assertThat(((Number) linha.get("tamanho_bytes")).longValue()).isEqualTo(bytes.length);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void arquivoAusenteERegeneradoNoLinkPublico() throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        Files.delete(arquivoDoPdf(id));
        MvcResult r = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/publico/propostas/" + token)).andReturn();
        assertThat(status(r)).isEqualTo(200);
        assertThat(textoDoPdf(r.getResponse().getContentAsByteArray())).contains("R$ 2.915,66");
    }

    @Test
    void reenvioComArquivoAusenteRegeneraSemMudarOLink() throws Exception {
        long id = orcamentoMisto();
        String link = enviar(id).get("linkPublico").asString();
        Files.delete(arquivoDoPdf(id));
        assertThat(enviar(id).get("linkPublico").asString()).isEqualTo(link);
        assertThat(Files.exists(arquivoDoPdf(id))).isTrue();
    }
}
