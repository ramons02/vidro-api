package br.com.artevidros.business.inicio;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;

/** Os quatro números do início. Dinheiro como texto decimal com duas casas. */
public record IndicadoresDTO(@JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal aprovadoNoMes, int orcamentosAbertos,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal aReceber, int obrasEmAndamento) {}
