package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;

/**
 * Totais do orçamento: área total (escala 4), área exibida (escala 2), valor dos itens, instalação e total (escala 2).
 */
public record ResultadoOrcamento(BigDecimal areaTotal, BigDecimal areaTotalExibicao, BigDecimal valorItens,
        BigDecimal valorInstalacao, BigDecimal valorTotal) {}
