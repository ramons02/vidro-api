package br.com.artevidros.business.orcamentos;

import br.com.artevidros.core.dtos.ErroCampo;
import java.util.List;

public interface IOrcamentoValidation {

    /** Erros de formato e faixa do pedido (viram 400). Com {@code salvamento}, a versão é obrigatória. */
    List<ErroCampo> validarRequest(OrcamentoRequest req, boolean salvamento);
}
