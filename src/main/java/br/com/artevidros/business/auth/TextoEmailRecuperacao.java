package br.com.artevidros.business.auth;

import org.springframework.web.util.HtmlUtils;

/** Texto do e-mail de recuperação de senha (pt-BR, identidade Arte Vidros, sem emoji). */
public final class TextoEmailRecuperacao {
    public static final String ASSUNTO = "Recuperação de senha - Arte Vidros";
    static final String PRAZO = "O link vale por 30 minutos e só pode ser usado uma vez.";
    static final String AVISO = "Se você não pediu a recuperação, ignore esta mensagem; sua senha não muda.";

    private TextoEmailRecuperacao() {}

    public static MensagemEmail montar(String para, String nome, String urlPublica, String token) {
        String base = urlPublica.endsWith("/") ? urlPublica.substring(0, urlPublica.length() - 1) : urlPublica;
        String link = base + "/sistema/redefinir-senha?token=" + token;
        String texto = "Olá, " + nome + ".\n\n"
                + "Recebemos um pedido para criar uma nova senha de acesso ao sistema da Arte Vidros.\n"
                + "Abra o link abaixo para definir a nova senha:\n\n" + link + "\n\n" + PRAZO + "\n" + AVISO + "\n\n"
                + "Arte Vidros - Tudo em vidros em um só lugar\n";
        String html = "<p>Olá, " + HtmlUtils.htmlEscape(nome) + ".</p>"
                + "<p>Recebemos um pedido para criar uma nova senha de acesso ao sistema da Arte Vidros.</p>"
                + "<p><a href=\"" + link + "\">Definir a nova senha</a></p>"
                + "<p>" + PRAZO + "</p><p>" + AVISO + "</p>"
                + "<p>Arte Vidros - Tudo em vidros em um só lugar</p>";
        return new MensagemEmail(para, ASSUNTO, texto, html);
    }
}
