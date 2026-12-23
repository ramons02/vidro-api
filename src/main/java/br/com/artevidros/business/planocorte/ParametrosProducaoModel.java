package br.com.artevidros.business.planocorte;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Parâmetros de produção (registro único): comprimento da barra e perda de serra, em cm. */
@Getter
@Setter
public class ParametrosProducaoModel extends BaseModel {
    private BigDecimal comprimentoBarraCm;
    private BigDecimal perdaSerraCm;
    private OffsetDateTime atualizadoEm;
}
