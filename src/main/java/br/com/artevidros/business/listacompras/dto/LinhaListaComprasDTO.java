package br.com.artevidros.business.listacompras.dto;

import java.math.BigDecimal;

/** Linha da lista de compras; quantidades e valores trafegam como número decimal. */
public record LinhaListaComprasDTO(Long materialId, String nome, String unidade, BigDecimal necessario,
        BigDecimal emEstoque, BigDecimal aComprar, BigDecimal precoUnitario, BigDecimal subtotal, boolean cadastrado) {}
