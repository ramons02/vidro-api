package br.com.artevidros.business.guiaobra;

/** Valor desejado da etapa (idempotente, sem alternância). */
public record EtapaRequest(Boolean concluida) {}
