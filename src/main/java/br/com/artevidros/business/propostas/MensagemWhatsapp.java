package br.com.artevidros.business.propostas;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/** Texto da mensagem e URL do WhatsApp (HU-13, FR-003 e FR-016). Só o primeiro nome do cliente entra na mensagem. */
public final class MensagemWhatsapp {
    private MensagemWhatsapp() {}

    public static String texto(String nomeCliente, String numeroFormatado, BigDecimal total, LocalDate validoAte,
            String link) {
        return "Olá, " + primeiroNome(nomeCliente) + "! Segue a proposta " + numeroFormatado + " da Arte Vidros, no valor de "
                + FormatoProposta.moeda(total) + ", válida até " + FormatoProposta.data(validoAte) + ": " + link;
    }

    /** Como {@link #texto(String, String, BigDecimal, LocalDate, String)}, com o link 3D em outra linha (HU-28, FR-004). */
    public static String texto(String nomeCliente, String numeroFormatado, BigDecimal total, LocalDate validoAte, String link,
            String link3d) {
        String base = texto(nomeCliente, numeroFormatado, total, validoAte, link);
        return link3d == null || link3d.isBlank() ? base : base + "\nVeja em 3D: " + link3d;
    }

    /** {@code https://wa.me/<telefone>?text=<mensagem codificada>}; espaço vira {@code %20}. */
    public static String url(String telefoneInternacional, String mensagem) {
        String codificada = URLEncoder.encode(mensagem, StandardCharsets.UTF_8).replace("+", "%20").replace("*", "%2A");
        return "https://wa.me/" + telefoneInternacional + "?text=" + codificada;
    }

    static String primeiroNome(String nome) {
        String limpo = nome == null ? "" : nome.trim();
        int espaco = limpo.indexOf(' ');
        return espaco < 0 ? limpo : limpo.substring(0, espaco);
    }
}
