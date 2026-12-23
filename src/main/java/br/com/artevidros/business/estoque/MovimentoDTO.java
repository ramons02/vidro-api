package br.com.artevidros.business.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Movimento no histórico do item. */
public record MovimentoDTO(Long id, TipoMovimento tipo, BigDecimal quantidade, BigDecimal saldoApos,
        LocalDate dataMovimento, String observacao, OffsetDateTime criadoEm) {}
