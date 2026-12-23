package br.com.artevidros.business.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Registro de entrada ou saída. O tipo chega como texto para a API explicar o erro. */
public record MovimentoRequest(String tipo, BigDecimal quantidade, LocalDate dataMovimento, String observacao) {}
