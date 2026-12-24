package br.com.artevidros.business.vidracaria;

/** Todos os campos são obrigatórios, menos o e-mail. Pontuação do CNPJ, do CEP e do telefone é aceita e removida. */
public record DadosVidracariaRequest(String nome, String cnpj, String logradouro, String numero, String bairro,
        String cidade, String uf, String cep, String telefone, String email) {}
