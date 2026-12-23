package br.com.artevidros.business.clientes;

/** Cadastro e edição de cliente. O {@code idLocal} (UUID em texto) só vale no cadastro. */
public record ClienteRequest(String nome, String telefone, String email, String endereco, String cidade, String idLocal) {}
