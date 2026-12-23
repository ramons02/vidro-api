package br.com.artevidros.business.auth;

public record RedefinirSenhaRequest(String token, String senhaNova, String confirmacao) {}
