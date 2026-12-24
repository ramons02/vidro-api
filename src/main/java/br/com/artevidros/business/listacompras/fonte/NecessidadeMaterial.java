package br.com.artevidros.business.listacompras.fonte;

import java.math.BigDecimal;

/**
 * Quantidade de um material exigida por um orçamento Aprovado, vinda de uma das fontes (plano de corte, projeto para
 * têmpera ou itens do orçamento). {@code materialId} é nulo quando a fonte não achou o material no cadastro; nesse
 * caso {@code nome} e {@code unidade} descrevem a necessidade.
 */
public record NecessidadeMaterial(Long materialId, String nome, String unidade, BigDecimal quantidade, Origem origem) {

    public enum Origem {
        PERFIL, VIDRO, FERRAGEM, ACESSORIO
    }
}
