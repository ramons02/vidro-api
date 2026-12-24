package br.com.artevidros.core.exceptions;

import br.com.artevidros.core.dtos.ErroCampo;
import java.util.List;

/** Regra de negócio não atendida (422) com a lista do que falta, um item por campo. */
public class RegraComCamposException extends BaseException {
    private final transient List<ErroCampo> erros;

    public RegraComCamposException(String mensagem, List<ErroCampo> erros) {
        super(mensagem);
        this.erros = List.copyOf(erros);
    }

    public List<ErroCampo> getErros() {
        return erros;
    }
}
