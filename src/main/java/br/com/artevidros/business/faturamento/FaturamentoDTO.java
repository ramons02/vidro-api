package br.com.artevidros.business.faturamento;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Faturamento do ano (recebido mais vendas externas) contra o limite do MEI. {@code limite} é o efetivo: o anual, ou o
 * proporcional ({@code mesesProporcionais}) no ano de abertura. {@code limiteHerdadoDe} é o ano do limite usado quando
 * o ano não tem o seu vigente; {@code vigenciaInicio} é a vigência do limite usado, se houver.
 */
public record FaturamentoDTO(int ano,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal faturamento,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal limite,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal limiteAnual,
        Integer mesesProporcionais,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal percentual,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal restante,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal excedente,
        AvisoLimite aviso,
        Integer limiteHerdadoDe,
        LocalDate vigenciaInicio) {}
