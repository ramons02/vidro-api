package br.com.artevidros.business.inicio;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/** Consultas de leitura sobre orçamentos para o início (HU-23). Sem regra: só o SQL. */
public interface IResumoOrcamentosQuery {

    /** Soma de {@code valor_total} dos Aprovados ativos decididos em {@code [inicio, fim)}; zero quando não há. */
    BigDecimal aprovadoNoPeriodo(OffsetDateTime inicio, OffsetDateTime fim);

    /** Quantidade de orçamentos ativos em Rascunho ou Enviado. */
    int contarAbertos();

    /** Quantidade de orçamentos ativos Aprovados sem entrega assinada em {@code entregas_obra}. */
    int contarObrasEmAndamento();

    /** Orçamentos ativos por {@code atualizado_em} e número decrescentes, até {@code limite}. */
    List<OrcamentoResumoDTO> ultimos(int limite);
}
