package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface ILancamentoFinanceiroService extends IGenericService<LancamentoFinanceiroDTO> {

    LancamentoFinanceiroDTO criar(LancamentoRequest req, Long usuarioId);

    LancamentoFinanceiroDTO atualizar(Long id, LancamentoRequest req);

    /** Exclusão lógica e idempotente. */
    void excluir(Long id);

    List<LancamentoFinanceiroDTO> gerarParcelas(ParcelasPadraoRequest req, Long usuarioId);
}
