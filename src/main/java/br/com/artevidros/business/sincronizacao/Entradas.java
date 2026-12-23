package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.core.exceptions.HttpException;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.UUID;
import org.springframework.http.HttpStatus;

/** Leitura das entradas de texto da sincronização; qualquer erro vira 400 com a mensagem do contrato. */
final class Entradas {
    static final String MSG_INVALIDO = "Pedido de sincronização inválido.";

    private Entradas() {}

    static OffsetDateTime data(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            // o "+" do fuso chega como espaço quando a data vai na URL sem codificação
            return OffsetDateTime.parse(texto.trim().replace(' ', '+'));
        } catch (DateTimeParseException e) {
            throw invalido();
        }
    }

    static UUID uuid(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(texto.trim());
        } catch (IllegalArgumentException e) {
            throw invalido();
        }
    }

    static HttpException invalido() {
        return new HttpException(HttpStatus.BAD_REQUEST, MSG_INVALIDO);
    }
}
