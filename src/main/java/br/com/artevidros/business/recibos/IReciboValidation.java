package br.com.artevidros.business.recibos;

import java.math.BigDecimal;
import java.time.LocalDate;

public interface IReciboValidation {

    /** Valor maior que zero, com duas casas (meio para cima). */
    BigDecimal valor(BigDecimal valor);

    /** Texto aparado, de 1 a 200 caracteres. */
    String referencia(String referencia);

    /** A data do recebimento é obrigatória e não pode ser futura. */
    LocalDate data(LocalDate data, LocalDate hoje);
}
