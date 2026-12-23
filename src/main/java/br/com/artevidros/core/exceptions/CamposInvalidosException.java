package br.com.artevidros.core.exceptions;

import br.com.artevidros.core.dtos.ErroCampo;
import java.util.List;

/** Requisição com um ou mais campos inválidos; vira 400 com um erro por campo. */
public class CamposInvalidosException extends BaseException {
    private final transient List<ErroCampo> erros;

    public CamposInvalidosException(List<ErroCampo> erros) {
        super("Corrija os campos indicados.");
        this.erros = List.copyOf(erros);
    }

    public List<ErroCampo> getErros() {
        return erros;
    }
}
