package br.com.artevidros.business.auth;

/** E-mail a enviar: destinatário, assunto, texto simples e HTML simples. */
public record MensagemEmail(String para, String assunto, String texto, String html) {}
