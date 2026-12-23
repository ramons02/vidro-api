package br.com.artevidros.business.clientes;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

/** Item do histórico do cliente. O valor sai como texto decimal com ponto e duas casas, por exemplo "1850.00". */
public record HistoricoItemDTO(TipoHistorico tipo, Long id, String titulo, String situacao,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valor, OffsetDateTime data) {

    public HistoricoItemDTO {
        if (valor != null) {
            valor = valor.setScale(2, RoundingMode.HALF_UP);
        }
    }
}
