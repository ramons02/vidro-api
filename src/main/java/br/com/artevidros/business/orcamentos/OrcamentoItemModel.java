package br.com.artevidros.business.orcamentos;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OrcamentoItemModel extends BaseModel {
    private Long orcamentoId;
    private int posicao;
    private TipoItemOrcamento tipo = TipoItemOrcamento.VIDRO;
    private Long materialId;
    private String vidroNome;
    private BigDecimal vidroPrecoM2;
    private BigDecimal larguraCm;
    private BigDecimal alturaCm;
    private int quantidade;
    private BigDecimal areaM2;
    private BigDecimal valorVidro;
    private BigDecimal valorItem;
    /** Escolhas do item de vidro (HU-36); os quatro são nulos em item antigo e em esquadria. */
    private String produto;
    private String modeloPeca;
    private Integer numFolhas;
    private String corFerragem;
    /** Só para o tipo ESQUADRIA; nulo no vidro. */
    private br.com.artevidros.business.orcamentos.esquadria.ItemEsquadriaModel esquadria;
}
