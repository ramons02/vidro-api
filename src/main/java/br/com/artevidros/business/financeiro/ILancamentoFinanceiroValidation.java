package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.dtos.ErroCampo;
import java.time.LocalDate;
import java.util.List;

public interface ILancamentoFinanceiroValidation {

    /** Erros de formato do corpo (obra, tipo, situação, valor, data, descrição); vazio quando válido. */
    List<ErroCampo> validarRequest(LancamentoRequest req);

    /** Regras de negócio do lançamento já montado; lança 422 com a mensagem do contrato. */
    void validar(LancamentoFinanceiroModel model, LocalDate hoje);
}
