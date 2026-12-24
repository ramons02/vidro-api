package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.validations.IGenericValidation;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface IEstoqueValidation extends IGenericValidation<EstoqueItemModel> {

    /** Quantidade de movimento: maior que zero e compatível com a unidade; devolve o valor validado. */
    BigDecimal quantidade(BigDecimal valor, UnidadeMaterial unidade);

    /** Mínimo: zero ou mais, pela mesma regra da unidade; vazio vale zero. */
    BigDecimal minimo(BigDecimal valor, UnidadeMaterial unidade);

    /** Data do movimento: vazia vale hoje; futura é recusada. */
    LocalDate data(LocalDate valor);

    void observacao(String valor);
}
