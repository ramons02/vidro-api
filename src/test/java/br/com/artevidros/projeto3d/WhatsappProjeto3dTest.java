package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.MensagemWhatsapp;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** HU-28 (T006/T008): link 3D na mensagem do WhatsApp. FR-004, CA-3. */
class WhatsappProjeto3dTest extends Projeto3dTesteBase {

    @Test
    void textoComLinkTresDEmOutraLinha() {
        String t = MensagemWhatsapp.texto("Maria Fernandes", "#0148", new BigDecimal("2915.66"), LocalDate.of(2027, 1, 7),
                "https://app.exemplo.com.br/api/publico/propostas/TOKEN", "https://app.exemplo.com.br/3d/T3D");
        assertThat(t).isEqualTo("Olá, Maria! Segue a proposta #0148 da Arte Vidros, no valor de R$ 2.915,66, válida até 07/01/2027:"
                + " https://app.exemplo.com.br/api/publico/propostas/TOKEN\nVeja em 3D: https://app.exemplo.com.br/3d/T3D");
    }

    @Test
    void semLinkTresDAMensagemFicaComoAntes() {
        String a = MensagemWhatsapp.texto("Maria", "#0001", BigDecimal.ONE, LocalDate.of(2027, 1, 7), "L");
        assertThat(MensagemWhatsapp.texto("Maria", "#0001", BigDecimal.ONE, LocalDate.of(2027, 1, 7), "L", null)).isEqualTo(a);
        assertThat(a).doesNotContain("Veja em 3D");
    }

    @Test
    void urlDoWhatsappCodificaAQuebraDeLinha() {
        assertThat(MensagemWhatsapp.url("5531988221010", "a\nb")).endsWith("a%0Ab");
    }

    @Test
    void envioCriaOLinkAntesDoPdfEPoeNaMensagem() throws Exception {
        long id = orcamentoMisto();
        var envio = enviar(id);
        String url3d = urlEsperada(tokenVigente(id));
        assertThat(envio.get("mensagem").asString()).endsWith("\nVeja em 3D: " + url3d);
        assertThat(envio.get("urlWhatsapp").asString()).contains("Veja%20em%203D");
        assertThat(qrCodesDoPdf(java.nio.file.Files.readAllBytes(arquivoDoPdf(id)))).containsExactly(url3d);
    }

    @Test
    void reenvioUsaOMesmoLinkEDesativadoNaoVaiParaAMensagem() throws Exception {
        long id = orcamentoMisto();
        String url3d = urlEsperada(token3dDe(id));
        assertThat(enviar(id).get("mensagem").asString()).contains("Veja em 3D: " + url3d);
        assertThat(enviar(id).get("mensagem").asString()).endsWith("Veja em 3D: " + url3d);
        desativar(id);
        String depois = enviar(id).get("mensagem").asString();
        assertThat(depois).doesNotContain("Veja em 3D");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM projeto_3d_links WHERE ativo", Integer.class)).isZero();
    }

    @Test
    void novoLinkDepoisDeEnviadoVaiNoReenvio() throws Exception {
        long id = orcamentoMisto();
        enviar(id);
        renovar(id);
        assertThat(enviar(id).get("mensagem").asString()).endsWith("Veja em 3D: " + urlEsperada(tokenVigente(id)));
    }

    private String token3dDe(long id) throws Exception {
        link(id);
        return tokenVigente(id);
    }
}
