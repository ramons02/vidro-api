package br.com.artevidros.business.orcamentos.vinculo;

import br.com.artevidros.business.materiais.VinculoMaterialVerificador;
import br.com.artevidros.business.orcamentos.IOrcamentoRepository;
import org.springframework.stereotype.Component;

/** Material usado em item de orçamento está em uso (HU-06). */
@Component
public class VinculoMaterialOrcamentos implements VinculoMaterialVerificador {
    private final IOrcamentoRepository repository;

    public VinculoMaterialOrcamentos(IOrcamentoRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean emUso(long materialId) {
        return repository.existePorMaterial(materialId);
    }
}
