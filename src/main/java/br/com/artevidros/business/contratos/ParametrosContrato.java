package br.com.artevidros.business.contratos;

import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;

/** Faixas de entrada, prazo e garantia (FR-003), usadas ao salvar o modelo e ao gerar o contrato. */
final class ParametrosContrato {
    static final String MSG_ENTRADA = "A entrada deve ficar entre 0 e 100.";
    static final String MSG_PRAZO = "O prazo deve ficar entre 1 e 365 dias úteis.";
    static final String MSG_GARANTIA = "A garantia deve ficar entre 0 e 120 meses.";

    private ParametrosContrato() {}

    static void entrada(BigDecimal v) {
        if (v == null || v.signum() < 0 || v.compareTo(new BigDecimal("100")) > 0) {
            throw invalido(MSG_ENTRADA);
        }
    }

    static void prazo(Integer v) {
        if (v == null || v < 1 || v > 365) {
            throw invalido(MSG_PRAZO);
        }
    }

    static void garantia(Integer v) {
        if (v == null || v < 0 || v > 120) {
            throw invalido(MSG_GARANTIA);
        }
    }

    static HttpException invalido(String mensagem) {
        return new HttpException(HttpStatus.BAD_REQUEST, mensagem);
    }
}
