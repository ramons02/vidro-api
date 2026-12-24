package br.com.artevidros.business.faturamento;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

public record VendaExternaDTO(Long id, LocalDate data, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor,
        String descricao) {}
