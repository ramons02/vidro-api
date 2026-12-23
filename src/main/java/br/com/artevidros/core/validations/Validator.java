package br.com.artevidros.core.validations;

public interface Validator<T> {
    void validar(T model);
}
