package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Fontes do faturamento. Isolada para trocar o critério se a contadora indicar outro (D1). */
public interface IFaturamentoConsulta {

    /**
     * Recebimento: receitas realizadas e ativas do financeiro com data em [inicio, fim) mais as vendas externas ativas
     * no período.
     */
    BigDecimal faturamento(LocalDate inicio, LocalDate fim);
}
