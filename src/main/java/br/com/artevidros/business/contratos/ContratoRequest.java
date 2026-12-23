package br.com.artevidros.business.contratos;

import java.math.BigDecimal;

/** Parâmetros omitidos usam os padrões do modelo vigente. */
public record ContratoRequest(Long orcamentoId, BigDecimal entradaPercentual, Integer prazoDiasUteis,
        Integer garantiaMeses, String contratanteComplemento) {}
