package br.com.artevidros.business.usuarios;


/** Criação de administrador. O perfil enviado pelo cliente é ignorado: é sempre Administrador. */
public record UsuarioCriarRequest(String nome, String email, String senhaProvisoria) {}
