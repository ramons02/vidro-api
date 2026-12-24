package br.com.artevidros.business.listacompras.fonte;

import br.com.artevidros.business.estoque.EstoqueItemModel;
import br.com.artevidros.business.estoque.IEstoqueRepository;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Lê o saldo atual dos itens ativos do estoque (HU-25). */
@Component
public class EstoqueAdaptador implements EstoqueConsulta {
    private final IEstoqueRepository estoque;

    public EstoqueAdaptador(IEstoqueRepository estoque) {
        this.estoque = estoque;
    }

    @Override
    public Map<Long, BigDecimal> saldos(Collection<Long> materialIds) {
        Map<Long, BigDecimal> mapa = new HashMap<>();
        if (materialIds.isEmpty()) {
            return mapa;
        }
        for (EstoqueItemModel i : estoque.buscar(null, false, false)) {
            if (materialIds.contains(i.getMaterialId())) {
                mapa.put(i.getMaterialId(), i.getQuantidade());
            }
        }
        return mapa;
    }
}
