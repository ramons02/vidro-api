package br.com.artevidros.business.projetotempera;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Registro de um envio do projeto para a beneficiadora (HU-16). */
@Getter
@Setter
public class EnvioTemperaModel extends BaseModel {
    private Long orcamentoId;
    /** Nulo significa "Sem fornecedor". */
    private Long fornecedorId;
    private CanalEnvio canal;
    private OffsetDateTime enviadoEm;
    private Long usuarioId;
}
