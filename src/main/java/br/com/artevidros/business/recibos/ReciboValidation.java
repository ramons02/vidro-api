package br.com.artevidros.business.recibos;

import br.com.artevidros.core.exceptions.HttpException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Regras de campo do recibo (FR-005 e FR-006). */
@Component
public class ReciboValidation implements IReciboValidation {
    static final String MSG_VALOR = "Informe um valor maior que zero.";
    static final String MSG_REFERENCIA = "Informe a referência do pagamento (até 200 caracteres).";
    static final String MSG_DATA_FUTURA = "A data não pode ser futura.";
    static final String MSG_DATA = "Informe a data do recebimento.";

    @Override
    public BigDecimal valor(BigDecimal valor) {
        if (valor == null) {
            throw invalido(MSG_VALOR);
        }
        BigDecimal v = valor.setScale(2, RoundingMode.HALF_UP);
        if (v.signum() <= 0) {
            throw invalido(MSG_VALOR);
        }
        return v;
    }

    @Override
    public String referencia(String referencia) {
        String r = referencia == null ? "" : referencia.trim();
        if (r.isEmpty() || r.length() > 200) {
            throw invalido(MSG_REFERENCIA);
        }
        return r;
    }

    @Override
    public LocalDate data(LocalDate data, LocalDate hoje) {
        if (data == null) {
            throw invalido(MSG_DATA);
        }
        if (data.isAfter(hoje)) {
            throw invalido(MSG_DATA_FUTURA);
        }
        return data;
    }

    private static HttpException invalido(String mensagem) {
        return new HttpException(HttpStatus.BAD_REQUEST, mensagem);
    }
}
