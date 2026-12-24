package br.com.artevidros.business.listacompras.fonte;

import br.com.artevidros.business.listacompras.fonte.NecessidadeMaterial.Origem;
import br.com.artevidros.business.projetotempera.IProjetoTemperaRepository;
import br.com.artevidros.business.projetotempera.IProjetoTemperaService;
import br.com.artevidros.business.projetotempera.ItemVidroTempera;
import br.com.artevidros.business.projetotempera.ProjetoTemperaDTO;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Soma a área em m² das peças do projeto para têmpera (HU-16) por material de vidro. Peças com erro de medida não têm
 * área e ficam de fora; o projeto já avisa essa pendência.
 */
@Component
public class ProjetoTemperaAdaptador implements ProjetoTemperaConsulta {
    private final IProjetoTemperaService projeto;
    private final IProjetoTemperaRepository itens;

    public ProjetoTemperaAdaptador(IProjetoTemperaService projeto, IProjetoTemperaRepository itens) {
        this.projeto = projeto;
        this.itens = itens;
    }

    @Override
    public List<NecessidadeMaterial> vidros(long orcamentoId) {
        ProjetoTemperaDTO p = projeto.projeto(orcamentoId);
        Map<Long, ItemVidroTempera> porItem = new HashMap<>();
        for (ItemVidroTempera i : itens.itensDoOrcamento(orcamentoId)) {
            porItem.put(i.itemId(), i);
        }
        Map<Long, BigDecimal> areas = new LinkedHashMap<>();
        Map<Long, String> nomes = new HashMap<>();
        for (ProjetoTemperaDTO.Grupo g : p.grupos()) {
            for (ProjetoTemperaDTO.Peca peca : g.pecas()) {
                ItemVidroTempera item = porItem.get(peca.itemId());
                if (item == null || peca.erro() != null || peca.areaM2() == null) {
                    continue;
                }
                areas.merge(item.materialId(), new BigDecimal(peca.areaM2()), BigDecimal::add);
                nomes.put(item.materialId(), item.materialNome());
            }
        }
        List<NecessidadeMaterial> lista = new ArrayList<>();
        areas.forEach((id, area) -> lista.add(new NecessidadeMaterial(id, nomes.get(id), "m²", area, Origem.VIDRO)));
        return lista;
    }
}
