package br.com.artevidros.business.privacidade;

/** Registro de um pedido do titular: guarda só o tipo, o titular (por id) e as datas, nunca nome nem contato. */
public record SolicitacaoRequest(String tipo, String titularTipo, Long titularId, String recebidaEm) {}
