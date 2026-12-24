package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;

public record VendaExternaRequest(LocalDate data, BigDecimal valor, String descricao) {}
