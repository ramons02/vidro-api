package br.com.artevidros.business.projetotempera;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Lapidação, furos e folgas de vidro guardadas de um item do orçamento (HU-16). */
@Getter
@Setter
public class ProjetoTemperaItemModel extends BaseModel {
    private Long orcamentoItemId;
    private Lapidacao lapidacao = Lapidacao.RETA;
    private int furosQuantidade;
    private BigDecimal furoDiametroMm;
    private String observacao;
    private BigDecimal descontoVidroLarguraCm;
    private BigDecimal descontoVidroAlturaCm;
    private OffsetDateTime folgasGuardadasEm;
    private OffsetDateTime atualizadoEm;
}
