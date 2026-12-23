package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.dtos.BaseDTO;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Linha como a tela a enxerga. Os decimais trafegam como texto com ponto (preço com 2 casas, medidas com 1). */
@Getter
@Setter
public class LinhaAluminioDTO extends BaseDTO {
    private String nome;
    private String precoMetro;
    private String trespasseCm;
    private String descontoAlturaCm;
    private String descontoVidroLarguraCm;
    private String descontoVidroAlturaCm;
    private OffsetDateTime dataHoraCriacao;
    private OffsetDateTime dataHoraAtualizacao;
}
