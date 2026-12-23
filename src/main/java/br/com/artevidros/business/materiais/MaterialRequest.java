package br.com.artevidros.business.materiais;

/**
 * Cadastro e edição de material. Categoria e unidade chegam como texto para a API explicar o erro; preço, como texto
 * decimal com ponto; {@code fornecedorId} é opcional (nulo desfaz o vínculo, HU-21).
 */
public record MaterialRequest(String nome, String categoria, String unidade, String preco, Integer espessuraMm,
        Boolean temperado, Long fornecedorId) {

    /** Pedido sem fornecedor. */
    public MaterialRequest(String nome, String categoria, String unidade, String preco, Integer espessuraMm,
            Boolean temperado) {
        this(nome, categoria, unidade, preco, espessuraMm, temperado, null);
    }

    /** Pedido sem espessura, indicador de temperado nem fornecedor. */
    public MaterialRequest(String nome, String categoria, String unidade, String preco) {
        this(nome, categoria, unidade, preco, null, null, null);
    }
}
