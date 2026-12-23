package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface ILinhaAluminioService extends IGenericService<LinhaAluminioDTO> {

    /** Lista ordenada por nome (sem diferenciar caixa); com {@code somenteAtivas} omite as inativas. */
    List<LinhaAluminioDTO> listar(boolean somenteAtivas);

    LinhaAluminioDTO cadastrar(LinhaAluminioRequest req);

    LinhaAluminioDTO atualizar(Long id, LinhaAluminioRequest req);

    /** Alterna ativa e inativa; devolve a linha já na nova situação. */
    LinhaAluminioDTO alternarSituacao(Long id);
}
