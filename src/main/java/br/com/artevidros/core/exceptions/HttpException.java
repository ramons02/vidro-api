package br.com.artevidros.core.exceptions;

import org.springframework.http.HttpStatus;

/** Erro com status HTTP próprio (401, 403, 429...) e dados opcionais no corpo da resposta. */
public class HttpException extends BaseException {
    private final HttpStatus status;
    private final transient Object dados;

    public HttpException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public HttpException(HttpStatus status, String message, Object dados) {
        super(message);
        this.status = status;
        this.dados = dados;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Object getDados() {
        return dados;
    }
}
