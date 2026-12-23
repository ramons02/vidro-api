package br.com.artevidros.business.materiais;

/** Cadastro e edição de material. Categoria e unidade chegam como texto para a API explicar o erro; preço, como texto decimal com ponto. */
public record MaterialRequest(String nome, String categoria, String unidade, String preco, Integer espessuraMm,
        Boolean temperado) {

    /** Pedido sem espessura nem indicador de temperado. */
    public MaterialRequest(String nome, String categoria, String unidade, String preco) {
        this(nome, categoria, unidade, preco, null, null);
    }
}
