package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.dtos.ErroCampo;
import br.com.artevidros.core.validations.IGenericValidation;
import java.util.List;

public interface ILinhaAluminioValidation extends IGenericValidation<LinhaAluminioModel> {

    /** Valida o pedido como digitado e devolve um erro por campo inválido. */
    List<ErroCampo> validarRequest(LinhaAluminioRequest req);
}
