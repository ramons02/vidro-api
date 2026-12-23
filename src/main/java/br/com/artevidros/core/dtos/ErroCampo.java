package br.com.artevidros.core.dtos;

/** Erro de validação de um campo da requisição, devolvido na lista {@code erros} do envelope. */
public record ErroCampo(String campo, String mensagem) {}
