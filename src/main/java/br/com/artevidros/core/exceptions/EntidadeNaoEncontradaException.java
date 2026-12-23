package br.com.artevidros.core.exceptions;

public class EntidadeNaoEncontradaException extends BaseException {

    public EntidadeNaoEncontradaException(String entidade, Long id) {
        super(entidade + " com id " + id + " não encontrado(a)");
    }
}
