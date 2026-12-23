package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.services.IGenericService;

public interface ITipologiaService extends IGenericService<TipologiaDTO> {

    /** Cadastra uma tipologia própria e devolve a tipologia gravada. */
    TipologiaDTO cadastrar(TipologiaRequest req);

    /** Exclusão lógica; só tipologia própria ativa. */
    void excluir(Long id);
}
