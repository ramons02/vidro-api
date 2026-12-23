package br.com.artevidros.business.orcamentos.esquadria;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Snapshot da esquadria de um item: nomes e parâmetros copiados, mais a lista de corte calculada. */
@Getter
@Setter
public class ItemEsquadriaModel extends BaseModel {
    private Long itemId;
    private Long tipologiaId;
    private String tipologiaNome;
    private Long linhaId;
    private String linhaNome;
    private Long corId;
    private String corNome;
    private int numFolhas;
    private boolean marcoMeiaEsquadria;
    private BigDecimal precoMetro;
    private BigDecimal trespasseCm;
    private BigDecimal descontoAlturaCm;
    private BigDecimal perfilTotalM;
    private BigDecimal valorPerfil;
    private List<CorteModel> cortes = new ArrayList<>();
}
