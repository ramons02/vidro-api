package br.com.artevidros.business.sincronizacao;

import java.util.List;

public interface ISincronizacaoService {

    /** Trata o lote em ordem, cada operação em transação própria e de forma idempotente pela chave. */
    List<ResultadoOperacaoDTO> processar(OperacoesRequest pedido);
}
