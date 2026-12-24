package br.com.artevidros.business.projeto3d.dto;

/** Estado do link do orçamento: NAO_CRIADO, VIGENTE ou DESATIVADO; a {@code url} só vem quando VIGENTE. */
public record EstadoProjeto3dDTO(String estado, String url) {}
