package br.com.artevidros.business.recibos;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ReciboRequest(Long orcamentoId, BigDecimal valor, String referencia, LocalDate dataRecebimento) {}
