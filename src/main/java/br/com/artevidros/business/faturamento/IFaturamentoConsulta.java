package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Fontes do faturamento. Isolada para trocar o critério se a contadora indicar outro (D1). */
public interface IFaturamentoConsulta {

    /** Soma de valor_total dos orçamentos aprovados com conclusão em [inicio, fim) mais as vendas externas ativas no período. */
    BigDecimal faturamento(LocalDate inicio, LocalDate fim);

    /** Orçamentos aprovados ativos sem data de conclusão: ficam fora do total. */
    SemData semDataConclusao();

    record SemData(int quantidade, BigDecimal valor) {}
}
