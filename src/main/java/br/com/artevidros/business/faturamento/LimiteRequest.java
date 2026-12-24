package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** {@code vigenciaInicio} opcional: sem ela o limite vale desde 1 de janeiro do ano. */
public record LimiteRequest(BigDecimal valor, LocalDate vigenciaInicio) {}
