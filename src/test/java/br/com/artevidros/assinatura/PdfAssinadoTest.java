package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.nio.file.Files;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-14 (T008): nova versão do PDF com a assinatura, servida também pelo link público. FR-006, SC-005, CA-5. */
class PdfAssinadoTest extends AssinaturaTesteBase {

    private static int imagens(byte[] pdf) throws Exception {
        int total = 0;
        try (PDDocument d = Loader.loadPDF(pdf)) {
            for (PDPage p : d.getPages()) {
                for (var nome : p.getResources().getXObjectNames()) {
                    if (p.getResources().isImageXObject(nome)) {
                        total++;
                    }
                }
            }
        }
        return total;
    }

    @Test
    void geraVersaoDoisAssinadaComTextoNomeCodigoEImagem() throws Exception {
        long id = orcamentoEnviado();
        byte[] antes = pdfBruto(id).getResponse().getContentAsByteArray();
        int imagensAntes = imagens(antes);
        assertThat(textoDoPdf(antes)).doesNotContain("Assinado eletronicamente em");

        JsonNode dto = assinar(id);
        var versoes = jdbc.queryForList("SELECT versao, assinada FROM propostas_pdf WHERE orcamento_id = ? ORDER BY versao", id);
        assertThat(versoes).hasSize(2);
        assertThat(versoes.get(0).get("assinada")).isEqualTo(false);
        assertThat(versoes.get(1).get("assinada")).isEqualTo(true);
        assertThat(versoes.get(1).get("versao")).isEqualTo(2);

        byte[] depois = pdfBruto(id).getResponse().getContentAsByteArray();
        String texto = textoDoPdf(depois);
        assertThat(texto).contains("Assinado eletronicamente em " + dto.get("assinadoEmTexto").asString())
                .contains("Maria Fernandes").contains(dto.get("codigoVerificacao").asString());
        assertThat(imagens(depois)).isEqualTo(imagensAntes + 1);
        assertThat(depois).isEqualTo(Files.readAllBytes(arquivoDoPdf(id)));
        String hashGravado = jdbc.queryForObject("SELECT hash_sha256 FROM propostas_pdf WHERE orcamento_id = ? AND versao = 2",
                String.class, id).trim();
        assertThat(hashGravado).isEqualTo(sha256(depois));
    }

    @Test
    void linkPublicoServeAVersaoAssinada() throws Exception {
        long id = orcamentoMisto();
        String token = token(enviar(id));
        assinar(id);
        MvcResult r = mvc.perform(get("/api/publico/propostas/" + token)).andReturn();
        assertThat(status(r)).isEqualTo(200);
        assertThat(textoDoPdf(r.getResponse().getContentAsByteArray())).contains("Assinado eletronicamente em");
    }

    @Test
    void arquivoAusenteERegeneradoComAAssinatura() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        Files.delete(arquivoDoPdf(id));
        String texto = textoDoPdf(pdfBruto(id).getResponse().getContentAsByteArray());
        assertThat(texto).contains("Assinado eletronicamente em").contains("Maria Fernandes");
    }

    @Test
    void propostaTrazOResumoDaAssinatura() throws Exception {
        long id = orcamentoEnviado();
        assertThat(corpo(propostaBruta(id)).get("dados").get("assinatura").isNull()).isTrue();
        JsonNode dto = assinar(id);
        JsonNode a = corpo(propostaBruta(id)).get("dados").get("assinatura");
        assertThat(a.get("assinadoEmTexto").asString()).isEqualTo(dto.get("assinadoEmTexto").asString());
        assertThat(a.get("assinadoPor").asString()).isEqualTo("Maria Fernandes");
        assertThat(a.get("codigoVerificacao").asString()).isEqualTo(dto.get("codigoVerificacao").asString());
        assertThat(a.has("imagemPng")).isFalse();
    }
}
