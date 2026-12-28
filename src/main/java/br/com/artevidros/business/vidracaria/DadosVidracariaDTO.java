package br.com.artevidros.business.vidracaria;

import java.time.OffsetDateTime;

public record DadosVidracariaDTO(String nome, String cnpj, String logradouro, String numero, String bairro,
        String cidade, String uf, String cep, String telefone, String email, String contatoPrivacidade, OffsetDateTime atualizadoEm) {}
