package br.com.artevidros.business.projeto3d.dto;

import java.math.BigDecimal;

public record PosicaoRequest(Long itemId, BigDecimal x, BigDecimal y, BigDecimal largura, BigDecimal rotacao, BigDecimal giro) {}
