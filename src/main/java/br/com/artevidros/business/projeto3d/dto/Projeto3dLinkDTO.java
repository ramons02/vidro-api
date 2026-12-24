package br.com.artevidros.business.projeto3d.dto;

import java.time.OffsetDateTime;

public record Projeto3dLinkDTO(Long orcamentoId, String url, OffsetDateTime criadoEm, boolean vigente) {}
