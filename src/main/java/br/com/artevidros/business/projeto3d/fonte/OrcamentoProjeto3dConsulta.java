package br.com.artevidros.business.projeto3d.fonte;

import br.com.artevidros.business.projeto3d.dto.ItemProjeto3dDTO;
import java.util.List;

/** Lê os itens do orçamento (HU-11 e HU-12) no formato do 3D. Se o formato deles mudar, só o adaptador muda. */
public interface OrcamentoProjeto3dConsulta {

    /** Itens ativos na ordem de posição. */
    List<ItemProjeto3dDTO> itens(long orcamentoId);

    /** Ids dos itens ativos, na mesma ordem de {@link #itens(long)}. */
    List<Long> idsDosItens(long orcamentoId);
}
