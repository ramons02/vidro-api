package br.com.artevidros.business.orcamentos.calculo;

import java.math.BigDecimal;

/** Linha da lista de corte: quantidade total (por unidade vezes a quantidade do item), medida em cm e ângulo 45 ou 90. */
public record Corte(int ordem, String peca, String perfil, int quantidade, BigDecimal medidaCm, int anguloGraus) {}
