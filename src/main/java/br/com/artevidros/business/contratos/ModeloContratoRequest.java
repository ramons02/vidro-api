package br.com.artevidros.business.contratos;

import java.math.BigDecimal;

/** Corpo do PUT do modelo; números ausentes ficam nulos e são recusados na validação. */
public record ModeloContratoRequest(String titulo, String texto, BigDecimal entradaPercentual, Integer prazoDiasUteis,
        Integer garantiaMeses) {}
