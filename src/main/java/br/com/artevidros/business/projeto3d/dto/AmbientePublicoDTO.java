package br.com.artevidros.business.projeto3d.dto;

import java.math.BigDecimal;

/** Ambiente na resposta pública: posição da peça e tamanho da foto, sem caminho de arquivo. */
public record AmbientePublicoDTO(int indiceItem, BigDecimal x, BigDecimal y, BigDecimal largura, BigDecimal rotacao,
        BigDecimal giro, int larguraPx, int alturaPx) {}
