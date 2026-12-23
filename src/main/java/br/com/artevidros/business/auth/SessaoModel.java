package br.com.artevidros.business.auth;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SessaoModel extends BaseModel {
    private Long usuarioId;
    private String tokenHash;
    private boolean manterConectado;
    private OffsetDateTime expiraEm;
    private OffsetDateTime revogadaEm;
}
