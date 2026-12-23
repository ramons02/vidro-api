package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.MensagemWhatsapp;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** HU-13 (T002): texto da mensagem e URL do WhatsApp. FR-003, FR-016. */
class MensagemWhatsappTest {
    private static final String LINK = "https://app.exemplo.com.br/api/publico/propostas/TOKEN";

    @Test
    void textoSegueOModeloExato() {
        String texto = MensagemWhatsapp.texto("Maria Fernandes", "#0148", new BigDecimal("2915.66"),
                LocalDate.of(2027, 1, 7), LINK);
        assertThat(texto).isEqualTo("Olá, Maria! Segue a proposta #0148 da Arte Vidros, no valor de R$ 2.915,66,"
                + " válida até 07/01/2027: " + LINK);
    }

    @Test
    void primeiroNomeIgnoraEspacosExtras() {
        String texto = MensagemWhatsapp.texto("  joão   da Silva ", "#0001", new BigDecimal("0.50"), LocalDate.of(2026, 12, 31), LINK);
        assertThat(texto).startsWith("Olá, joão! Segue a proposta #0001");
        assertThat(texto).contains("R$ 0,50");
    }

    @Test
    void totalComMilharEVirgula() {
        assertThat(MensagemWhatsapp.texto("A", "#0001", new BigDecimal("1234567.80"), LocalDate.of(2026, 12, 31), LINK))
                .contains("R$ 1.234.567,80");
    }

    @Test
    void urlCodificaOTextoEUsaOTelefoneInternacional() {
        String url = MensagemWhatsapp.url("5531988221010", "Olá, Maria! Valor R$ 1,00: https://x.br/a?b=c");
        assertThat(url).startsWith("https://wa.me/5531988221010?text=");
        assertThat(url).contains("Ol%C3%A1%2C%20Maria%21%20Valor%20R%24%201%2C00%3A%20https%3A%2F%2Fx.br%2Fa%3Fb%3Dc");
        assertThat(url).doesNotContain(" ").doesNotContain("+");
    }
}
