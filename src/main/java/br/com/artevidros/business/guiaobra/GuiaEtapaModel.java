package br.com.artevidros.business.guiaobra;

import br.com.artevidros.core.domains.BaseModel;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Etapa de uma das listas da guia de um orçamento (HU-18). */
@Getter
@Setter
public class GuiaEtapaModel extends BaseModel {
    private Long orcamentoId;
    private ListaGuia lista;
    private int ordem;
    private String descricao;
    private boolean concluida;
    private OffsetDateTime concluidaEm;
}
