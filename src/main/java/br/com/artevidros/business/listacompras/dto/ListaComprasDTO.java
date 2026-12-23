package br.com.artevidros.business.listacompras.dto;

import java.math.BigDecimal;
import java.util.List;

/** Lista de compras de um orçamento Aprovado, calculada a cada chamada e nunca gravada. */
public record ListaComprasDTO(Long orcamentoId, String numero, boolean abaterEstoque, List<GrupoFornecedorDTO> grupos,
        BigDecimal totalGeral, List<String> avisos) {}
