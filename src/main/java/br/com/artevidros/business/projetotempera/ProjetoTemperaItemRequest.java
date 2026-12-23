package br.com.artevidros.business.projetotempera;

/** Lapidação e furos de um item. O diâmetro chega como texto decimal com ponto (a vírgula também é aceita). */
public record ProjetoTemperaItemRequest(String lapidacao, Integer furosQuantidade, String furoDiametroMm,
        String observacao) {}
