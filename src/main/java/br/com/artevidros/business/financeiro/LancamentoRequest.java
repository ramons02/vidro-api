package br.com.artevidros.business.financeiro;

import java.time.LocalDate;

/** Corpo de criação e de edição. O valor chega como texto com ponto decimal; a API não arredonda em silêncio. */
public record LancamentoRequest(Long orcamentoId, String tipo, String situacao, LocalDate dataLancamento,
        LocalDate vencimento, String valor, String descricao) {}
