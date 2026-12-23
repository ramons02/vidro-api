package br.com.artevidros.business.inicio;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;

/** Orçamento como aparece na lista "Últimos orçamentos". */
public record OrcamentoResumoDTO(Long id, String numeroFormatado, String clienteNome, String descricao, String status,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valorTotal) {}
