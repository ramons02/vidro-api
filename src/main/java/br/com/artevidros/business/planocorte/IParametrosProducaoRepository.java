package br.com.artevidros.business.planocorte;

import java.math.BigDecimal;

public interface IParametrosProducaoRepository {

    /** O registro único de parâmetros. */
    ParametrosProducaoModel buscar();

    /** Grava os dois parâmetros, renova {@code atualizado_em} e devolve o registro. */
    ParametrosProducaoModel atualizar(BigDecimal comprimentoBarraCm, BigDecimal perdaSerraCm);
}
