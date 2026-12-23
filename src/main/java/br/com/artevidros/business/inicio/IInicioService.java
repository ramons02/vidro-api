package br.com.artevidros.business.inicio;

public interface IInicioService {

    /** Resumo da tela Início do usuário logado. Falha em qualquer fonte vira 500 com mensagem padrão. */
    InicioDTO resumo(Long usuarioId);
}
