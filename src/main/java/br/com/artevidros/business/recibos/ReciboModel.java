package br.com.artevidros.business.recibos;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReciboModel extends BaseModel {
    private int numero;
    private Long orcamentoId;
    private String numeroOrcamento;
    private String clienteNome;
    private BigDecimal valor;
    private String referencia;
    private LocalDate dataRecebimento;
    private Long usuarioId;
}
