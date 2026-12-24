package br.com.artevidros.business.projeto3d.dto;

import java.math.BigDecimal;

/** Posição da peça: x e y são o centro e largura a largura dela, em frações da foto; ângulos em graus. */
public record PosicaoAmbienteDTO(Long itemId, BigDecimal x, BigDecimal y, BigDecimal largura, BigDecimal rotacao,
        BigDecimal giro) {}
