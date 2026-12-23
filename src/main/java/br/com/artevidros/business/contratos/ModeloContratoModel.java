package br.com.artevidros.business.contratos;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ModeloContratoModel extends BaseModel {
    private int versao;
    private String titulo;
    private String texto;
    private BigDecimal entradaPercentual;
    private int prazoDiasUteis;
    private int garantiaMeses;
    private boolean exemplo;
    private Long usuarioId;
}
