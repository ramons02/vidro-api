package br.com.artevidros.business.faturamento;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;

/** Faturamento do ano contra o limite do MEI. {@code limiteHerdadoDe} é o ano do limite usado quando o ano não tem o seu. */
public record FaturamentoDTO(int ano,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal faturamento,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal limite,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal restante,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal excedente,
        AvisoLimite aviso,
        SemDataConclusao semDataConclusao,
        Integer limiteHerdadoDe) {

    public record SemDataConclusao(int quantidade, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor) {}
}
