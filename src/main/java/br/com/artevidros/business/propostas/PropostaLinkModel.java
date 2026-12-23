package br.com.artevidros.business.propostas;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PropostaLinkModel extends BaseModel {
    private Long orcamentoId;
    private String token;
    private OffsetDateTime expiraEm;
    private OffsetDateTime revogadoEm;
}
