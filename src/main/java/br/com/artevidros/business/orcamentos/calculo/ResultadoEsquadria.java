package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;
import java.util.List;

/**
 * Resultado da esquadria: lista de corte, metros de perfil (escala 3 e exibição com escala 2), valor do perfil, área
 * do vão (escala 4), valor do vidro e valor do item (escala 2).
 */
public record ResultadoEsquadria(List<Corte> cortes, BigDecimal perfilTotalM, BigDecimal perfilTotalExibicao,
        BigDecimal valorPerfil, BigDecimal area, BigDecimal valorVidro, BigDecimal valorItem) {}
