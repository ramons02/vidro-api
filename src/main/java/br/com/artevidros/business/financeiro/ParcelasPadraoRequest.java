package br.com.artevidros.business.financeiro;

import java.time.LocalDate;

/** Entrada e restante da obra. O percentual da entrada é inteiro de 1 a 99; ausente vale 50. */
public record ParcelasPadraoRequest(Long orcamentoId, Integer percentualEntrada, LocalDate vencimentoEntrada,
        LocalDate vencimentoSaldo) {}
