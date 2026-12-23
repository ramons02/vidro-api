package br.com.artevidros.business.propostas;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PropostaPdfModel extends BaseModel {
    private Long orcamentoId;
    private int versao;
    private String caminho;
    private long tamanhoBytes;
    private String hashSha256;
    private boolean assinada;
    private OffsetDateTime geradoEm;
}
