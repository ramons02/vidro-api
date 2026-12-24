package br.com.artevidros.business.privacidade;

/**
 * Pedido de eliminação: exige a palavra ELIMINAR digitada. {@code pessoaFisica} (opcional, para fornecedor) manda
 * anonimizar também o nome do fornecedor.
 */
public record EliminacaoRequest(String confirmacao, String recebidaEm, Boolean pessoaFisica) {}
