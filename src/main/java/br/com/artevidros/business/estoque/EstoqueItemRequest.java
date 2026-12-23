package br.com.artevidros.business.estoque;

import java.math.BigDecimal;

/** Adicionar item ({@code materialId} obrigatório) ou alterar o mínimo (só {@code quantidadeMinima}). */
public record EstoqueItemRequest(Long materialId, BigDecimal quantidadeMinima) {}
