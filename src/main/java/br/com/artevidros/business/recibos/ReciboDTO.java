package br.com.artevidros.business.recibos;

import br.com.artevidros.core.dtos.BaseDTO;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** {@code whatsappCliente} é lido do cadastro na hora (só dígitos) e nunca gravado. */
@Getter
@Setter
public class ReciboDTO extends BaseDTO {
    private int numero;
    private Long orcamentoId;
    private String numeroOrcamento;
    private String clienteNome;
    private BigDecimal valor;
    private String referencia;
    private LocalDate dataRecebimento;
    private String whatsappCliente;
}
