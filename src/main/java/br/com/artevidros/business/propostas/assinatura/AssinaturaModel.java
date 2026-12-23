package br.com.artevidros.business.propostas.assinatura;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Assinatura eletrônica da proposta: única por orçamento e imutável (HU-14). */
@Getter
@Setter
public class AssinaturaModel extends BaseModel {
    private Long orcamentoId;
    private byte[] imagemPng;
    private String imagemSha256;
    private String documentoHash;
    private OffsetDateTime assinadoEm;
    private String assinadoPor;
    private String ip;
    private String aparelho;
    private String codigoVerificacao;
}
