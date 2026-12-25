package br.com.artevidros.core.exceptions;

import org.springframework.http.HttpStatus;

/** Erro com status HTTP próprio (401, 403, 429...) e dados opcionais no corpo da resposta. */
public class HttpException extends BaseException {
    private final HttpStatus status;
    private final transient Object dados;
    private final transient java.util.Map<String, String> cabecalhos;

    public HttpException(HttpStatus status, String message) {
        this(status, message, null);
    }

    public HttpException(HttpStatus status, String message, Object dados) {
        this(status, message, dados, java.util.Map.of());
    }

    /** Com cabeçalhos extras na resposta (por exemplo, Retry-After). */
    public HttpException(HttpStatus status, String message, Object dados, java.util.Map<String, String> cabecalhos) {
        super(message);
        this.status = status;
        this.dados = dados;
        this.cabecalhos = cabecalhos;
    }

    public java.util.Map<String, String> getCabecalhos() {
        return cabecalhos;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Object getDados() {
        return dados;
    }
}
