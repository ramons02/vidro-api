package br.com.artevidros.business.planocorte;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Registro de um envio do plano de corte para a serralheria (HU-17). */
@Getter
@Setter
public class EnvioPlanoCorteModel extends BaseModel {
    private Long orcamentoId;
    private OffsetDateTime enviadoEm;
    private Long usuarioId;
}
