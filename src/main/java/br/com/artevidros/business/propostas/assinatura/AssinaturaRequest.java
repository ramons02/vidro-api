package br.com.artevidros.business.propostas.assinatura;

/** PNG em base64 puro, sem o prefixo data:image/png;base64. */
public record AssinaturaRequest(String imagemPng) {}
