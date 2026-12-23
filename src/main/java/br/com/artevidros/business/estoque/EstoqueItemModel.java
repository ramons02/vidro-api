package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** Item de estoque: um material controlado, com quantidade atual e mínima. */
@Getter
@Setter
public class EstoqueItemModel extends BaseModel {
    private Long materialId;
    private BigDecimal quantidade = BigDecimal.ZERO;
    private BigDecimal quantidadeMinima = BigDecimal.ZERO;

    /** Campos de leitura, vindos da junção com materiais e fornecedores. */
    private String nome;
    private UnidadeMaterial unidade;
    private String fornecedorNome;
    private boolean materialAtivo;
}
