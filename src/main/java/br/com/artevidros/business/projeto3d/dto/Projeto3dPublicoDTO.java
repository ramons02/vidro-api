package br.com.artevidros.business.projeto3d.dto;

import java.util.List;

/** Resposta pública: nome da empresa e itens. Nada de cliente, valores, número do orçamento ou observações. */
public record Projeto3dPublicoDTO(String empresa, List<ItemProjeto3dDTO> itens) {}
