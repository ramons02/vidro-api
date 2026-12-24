package br.com.artevidros.business.contratos;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ContratoModel extends BaseModel {
    private Long orcamentoId;
    private Long modeloId;
    private String numeroOrcamento;
    private String contratanteNome;
    private String contratanteComplemento;
    private String titulo;
    private String texto;
    private BigDecimal valorTotal;
    private BigDecimal entradaPercentual;
    private BigDecimal valorEntrada;
    private int prazoDiasUteis;
    private int garantiaMeses;
    private LocalDate emitidoEm;
    private Long usuarioId;
}
