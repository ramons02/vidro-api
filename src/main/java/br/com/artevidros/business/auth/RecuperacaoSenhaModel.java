package br.com.artevidros.business.auth;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RecuperacaoSenhaModel extends BaseModel {
    private Long usuarioId;
    private String tokenHash;
    private OffsetDateTime expiraEm;
    private OffsetDateTime usadoEm;
}
