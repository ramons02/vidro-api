package br.com.artevidros.business.estoque;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** Entrada ou saída de um item. Imutável depois de gravado. */
@Getter
@Setter
public class EstoqueMovimentoModel extends BaseModel {
    private Long estoqueItemId;
    private TipoMovimento tipo;
    private BigDecimal quantidade;
    private BigDecimal saldoApos;
    private LocalDate dataMovimento;
    private String observacao;
    private Long usuarioId;
}
