package br.com.artevidros.business.projeto3d.dto;

/**
 * Estado do link do orçamento: NAO_CRIADO, VIGENTE ou DESATIVADO; a {@code url} só vem quando VIGENTE. Traz também a foto
 * do local e a posição da peça, quando existirem.
 */
public record EstadoProjeto3dDTO(String estado, String url, FotoAmbienteDTO foto, PosicaoAmbienteDTO posicao) {}
