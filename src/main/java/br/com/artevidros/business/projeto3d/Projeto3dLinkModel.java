package br.com.artevidros.business.projeto3d;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Ligação de um orçamento com um token público. Um vigente por orçamento; desativar o torna inválido. */
@Getter
@Setter
public class Projeto3dLinkModel extends BaseModel {
    private Long orcamentoId;
    private String token;
    private Long usuarioId;
    private OffsetDateTime revogadoEm;
}
