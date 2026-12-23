package br.com.artevidros.business.fornecedores;

import java.util.List;

/** Cadastro e edição de fornecedor. Categorias chegam como texto para a API explicar o erro. */
public record FornecedorRequest(String nome, String telefone, String whatsapp, List<String> categorias,
        String descricao, Integer prazoMedioDias) {}
