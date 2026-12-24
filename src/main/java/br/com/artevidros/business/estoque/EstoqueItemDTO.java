package br.com.artevidros.business.estoque;

import br.com.artevidros.core.dtos.BaseDTO;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** Item de estoque como a tela o enxerga. A unidade vai para exibição ("m²", "un", "kit", "barra"). */
@Getter
@Setter
public class EstoqueItemDTO extends BaseDTO {
    private Long materialId;
    private String nome;
    private String unidade;
    private String fornecedorNome;
    private BigDecimal quantidade;
    private BigDecimal quantidadeMinima;
    private boolean baixo;
}
