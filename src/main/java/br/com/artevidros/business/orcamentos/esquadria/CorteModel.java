package br.com.artevidros.business.orcamentos.esquadria;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CorteModel extends BaseModel {
    private Long itemId;
    private int ordem;
    private String peca;
    private String perfil;
    private int quantidade;
    private BigDecimal medidaCm;
    private int anguloGraus;
}
