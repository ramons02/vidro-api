package br.com.artevidros.business.clientes;

/** Cadastro e edição de cliente. O {@code idLocal} (UUID em texto) só vale no cadastro. */
public record ClienteRequest(String nome, String telefone, String email, String endereco, String cidade, String idLocal,
        String documento, String numero, String bairro, String uf, String cep) {

    /** Sem os dados fiscais (HU-30). Nos campos fiscais, nulo mantém o valor gravado e texto vazio apaga. */
    public ClienteRequest(String nome, String telefone, String email, String endereco, String cidade, String idLocal) {
        this(nome, telefone, email, endereco, cidade, idLocal, null, null, null, null, null);
    }
}
