package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.validations.IGenericValidation;
import java.util.List;

public interface IFornecedorValidation extends IGenericValidation<FornecedorModel> {

    /** Valida o pedido como digitado e devolve um erro por campo inválido, sem repetir o valor. */
    List<ErroCampo> validarRequest(FornecedorRequest req);
}
