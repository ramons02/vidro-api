package br.com.artevidros.core.validations;

import br.com.artevidros.core.exceptions.NegocioException;

/** Validações comuns, reaproveitadas pelo {Modulo}Validation. Os formatos aceitam valor vazio. */
public abstract class GenericValidation<T> implements Validator<T> {

    protected void naoNulo(Object valor, String campo) {
        if (valor == null) {
            throw new NegocioException(campo + " é obrigatório");
        }
    }

    protected void naoVazio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new NegocioException(campo + " é obrigatório");
        }
    }

    protected void validarCpf(String cpf) {
        validarFormato(cpf, "\\d{11}", "CPF deve ter 11 dígitos");
    }

    protected void validarCnpj(String cnpj) {
        validarFormato(cnpj, "[A-Z0-9]{12}\\d{2}", "CNPJ deve ter 14 caracteres");
    }

    protected void validarTelefone(String telefone) {
        validarFormato(telefone == null ? null : telefone.replaceAll("[\\s()+-]", ""), "\\d{10,11}",
                "Telefone deve ter 10 ou 11 dígitos");
    }

    protected void validarEmail(String email) {
        validarFormato(email, "[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}", "E-mail inválido");
    }

    protected void validarFormato(String valor, String regex, String mensagem) {
        if (valor != null && !valor.isBlank() && !valor.matches(regex)) {
            throw new NegocioException(mensagem);
        }
    }
}
