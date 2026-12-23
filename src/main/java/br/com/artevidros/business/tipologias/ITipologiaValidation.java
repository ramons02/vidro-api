package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.validations.IGenericValidation;
import java.util.List;

public interface ITipologiaValidation extends IGenericValidation<TipologiaModel> {

    /** Valida o pedido como digitado e devolve um erro por campo inválido. */
    List<ErroCampo> validarRequest(TipologiaRequest req);
}
