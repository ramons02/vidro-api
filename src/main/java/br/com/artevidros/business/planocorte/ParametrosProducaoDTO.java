package br.com.artevidros.business.planocorte;

/** Medidas em cm como texto decimal com ponto, nunca como ponto flutuante. */
public record ParametrosProducaoDTO(String comprimentoBarraCm, String perdaSerraCm) {}
