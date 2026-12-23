package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.dtos.BaseDTO;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Tipologia como a tela a enxerga. Os decimais trafegam como texto com ponto (1 casa). */
@Getter
@Setter
public class TipologiaDTO extends BaseDTO {
    private String nome;
    private CategoriaTipologia categoria;
    private int folhas;
    private ModeloTipologia modelo;
    private boolean propria;
    private Long linhaAluminioId;
    private String linhaAluminioNome;
    private String trespasseCm;
    private String descontoAlturaCm;
    private Boolean meiaEsquadria;
    private OffsetDateTime dataHoraCriacao;
}
