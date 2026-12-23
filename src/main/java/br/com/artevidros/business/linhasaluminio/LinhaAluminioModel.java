package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LinhaAluminioModel extends BaseModel {
    private String nome;
    private BigDecimal precoMetro;
    private BigDecimal trespasseCm;
    private BigDecimal descontoAlturaCm;
    private OffsetDateTime dataHoraAtualizacao;
}
