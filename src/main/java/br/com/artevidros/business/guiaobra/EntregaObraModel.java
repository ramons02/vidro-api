package br.com.artevidros.business.guiaobra;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Assinatura final de entrega da obra (HU-18); no máximo uma por orçamento. */
@Getter
@Setter
public class EntregaObraModel extends BaseModel {
    private Long orcamentoId;
    private byte[] assinaturaPng;
    private OffsetDateTime assinadoEm;
    private Long usuarioId;
    /** Preenchido só na leitura, pela junção com usuarios. */
    private String usuarioNome;
}
