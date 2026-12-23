package br.com.artevidros.core.exceptions;

import java.time.OffsetDateTime;

public record ErrorResponse(String message, Severity severity, int status, OffsetDateTime timestamp) {

    public ErrorResponse(String message, Severity severity, int status) {
        this(message, severity, status, OffsetDateTime.now());
    }
}
