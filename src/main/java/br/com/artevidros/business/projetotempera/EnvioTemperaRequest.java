package br.com.artevidros.business.projetotempera;

/** Registro de envio: fornecedor do grupo (nulo para "Sem fornecedor") e canal (PDF ou WHATSAPP). */
public record EnvioTemperaRequest(Long fornecedorId, String canal) {}
