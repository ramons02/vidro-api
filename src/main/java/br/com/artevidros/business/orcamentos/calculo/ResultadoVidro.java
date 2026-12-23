package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;

/** Resultado do cálculo do vidro: área (escala 4), área exibida (escala 2) e valor (escala 2). */
public record ResultadoVidro(BigDecimal area, BigDecimal areaExibicao, BigDecimal valor) {}
