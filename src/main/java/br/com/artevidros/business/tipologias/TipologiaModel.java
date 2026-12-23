package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TipologiaModel extends BaseModel {
    private String nome;
    private CategoriaTipologia categoria;
    private int folhas;
    private ModeloTipologia modelo;
    private boolean propria;
    private Long linhaAluminioId;
    /** Preenchido só na leitura, pela junção com a linha. */
    private String linhaAluminioNome;
    private BigDecimal trespasseCm;
    private BigDecimal descontoAlturaCm;
    private Boolean meiaEsquadria;
}
