package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** Registro de uma operação já tratada, para repetir a mesma resposta se a chave voltar. */
@Getter
@Setter
public class OperacaoSincronizadaModel extends BaseModel {
    private UUID chave;
    private UUID dispositivoId;
    private TipoOperacao tipo;
    private Long orcamentoId;
    private ResultadoOperacao resultado;
    private String mensagem;
    private OffsetDateTime editadoEm;
    /** Resposta devolvida ao aparelho, em JSON. */
    private String resposta;
}
