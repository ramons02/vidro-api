package br.com.artevidros.business.clientes;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.validations.IGenericValidation;
import java.util.List;

public interface IClienteValidation extends IGenericValidation<ClienteModel> {

    /** Valida os dados digitados (antes da normalização) e devolve um erro por campo inválido, sem repetir o valor. */
    List<ErroCampo> validarRequest(ClienteRequest req, boolean cadastro);
}
