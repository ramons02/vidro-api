package br.com.artevidros.business.tipologias;

/**
 * Cadastro de tipologia própria. Categoria e modelo chegam como texto para a API devolver mensagem própria
 * quando inválidos; os decimais chegam como texto com ponto (a vírgula também é aceita).
 */
public record TipologiaRequest(String nome, String categoria, Integer folhas, String modelo, Long linhaAluminioId,
        String trespasseCm, String descontoAlturaCm, Boolean meiaEsquadria) {}
