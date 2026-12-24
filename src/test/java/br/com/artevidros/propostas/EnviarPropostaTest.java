package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.nio.file.Files;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-13 (T012): envio, congelamento, PDF v1, link e URL do WhatsApp. FR-003, FR-004, FR-009, CA-3, CA-4. */
class EnviarPropostaTest extends PropostaTesteBase {

    @Test
    void rascunhoViraEnviadoEDevolveOLinkEAUrlDoWhatsapp() throws Exception {
        long id = orcamentoMisto();
        MvcResult r = enviarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Proposta pronta para envio.");
        JsonNode e = corpo(r).get("dados");
        LocalDate ate = LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(15);
        assertThat(e.get("status").asString()).isEqualTo("ENVIADO");
        assertThat(e.get("enviadoEm").asString()).isNotBlank();
        assertThat(e.get("validoAte").asString()).isEqualTo(ate.toString());
        String token = token(e);
        assertThat(token).hasSize(43).matches("[A-Za-z0-9_-]{43}");
        assertThat(e.get("linkPublico").asString()).isEqualTo(BASE_PUBLICA + "/api/publico/propostas/" + token);
        String esperado = "Olá, Maria! Segue a proposta #0001 da Arte Vidros, no valor de R$ 2.915,66, válida até "
                + ate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + ": " + e.get("linkPublico").asString();
        // HU-28: o link 3D vai em outra linha, depois do link do PDF
        assertThat(e.get("mensagem").asString()).startsWith(esperado + "\nVeja em 3D: " + BASE_PUBLICA + "/3d/");
        assertThat(e.get("urlWhatsapp").asString()).startsWith("https://wa.me/" + TELEFONE_E164 + "?text=Ol%C3%A1%2C%20Maria");
    }

    @Test
    void congelaEGravaOEstadoNoBanco() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        Map<String, Object> o = jdbc.queryForMap("SELECT status, congelado_em, enviado_em, valido_ate FROM orcamentos WHERE id = ?", id);
        assertThat(o.get("status")).isEqualTo("ENVIADO");
        assertThat(o.get("congelado_em")).isNotNull();
        assertThat(o.get("enviado_em")).isNotNull();
        assertThat(o.get("valido_ate").toString()).isEqualTo(LocalDate.now(ZoneId.of("America/Sao_Paulo")).plusDays(15).toString());
        JsonNode dto = corpo(chamar(get("/api/orcamentos/" + id))).get("dados");
        assertThat(dto.get("status").asString()).isEqualTo("ENVIADO");
        assertThat(dto.get("enviadoEm").asString()).isNotBlank();
        assertThat(dto.get("validoAte").asString()).isEqualTo(o.get("valido_ate").toString());
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoPadrao(), 1)))).isEqualTo(409);
    }

    @Test
    void gravaOPdfVersao1ComHashETamanho() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        Map<String, Object> pdf = jdbc.queryForMap("SELECT * FROM propostas_pdf WHERE orcamento_id = ?", id);
        assertThat(((Number) pdf.get("versao")).intValue()).isEqualTo(1);
        assertThat((Boolean) pdf.get("assinada")).isFalse();
        assertThat(pdf.get("caminho").toString()).isEqualTo("propostas/" + id + "/proposta-0001-v1.pdf");
        byte[] bytes = Files.readAllBytes(arquivoDoPdf(id));
        assertThat(new String(bytes, 0, 5)).isEqualTo("%PDF-");
        assertThat(pdf.get("hash_sha256").toString().trim()).isEqualTo(sha256(bytes));
        assertThat(((Number) pdf.get("tamanho_bytes")).longValue()).isEqualTo(bytes.length);
        String texto = textoDoPdf(bytes);
        assertThat(texto).contains("#0001", "Maria Fernandes", "R$ 2.915,66", "Janela 4 folhas, Suprema 25, Branco");
        assertThat(texto).doesNotContain("Rascunho");
    }

    @Test
    void criaOLinkQueExpiraNoFimDoDiaDaValidade() throws Exception {
        long id = orcamentoMisto();
        JsonNode e = enviar(id);
        Map<String, Object> l = jdbc.queryForMap("SELECT token, expira_em, revogado_em FROM proposta_links WHERE orcamento_id = ?", id);
        assertThat(l.get("token").toString().trim()).isEqualTo(token(e));
        assertThat(l.get("revogado_em")).isNull();
        LocalDate ate = LocalDate.parse(e.get("validoAte").asString());
        java.time.Instant esperado = ate.plusDays(1).atStartOfDay(ZoneId.of("America/Sao_Paulo")).toInstant();
        assertThat(((Timestamp) l.get("expira_em")).toInstant()).isEqualTo(esperado);
    }

    @Test
    void oPdfAutenticadoDeUmEnviadoEOArquivoGravado() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        MvcResult r = pdfBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Content-Disposition")).isEqualTo("inline; filename=\"proposta-0001.pdf\"");
        assertThat(r.getResponse().getContentAsByteArray()).isEqualTo(Files.readAllBytes(arquivoDoPdf(id)));
    }
}
