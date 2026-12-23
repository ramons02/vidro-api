package br.com.artevidros.business.estoque.vinculo;

import br.com.artevidros.business.estoque.IEstoqueRepository;
import br.com.artevidros.business.materiais.VinculoMaterialVerificador;
import org.springframework.stereotype.Component;

/** Material com item de estoque, ativo ou não, está em uso (HU-06). */
@Component
public class VinculoMaterialEstoque implements VinculoMaterialVerificador {
    private final IEstoqueRepository repository;

    public VinculoMaterialEstoque(IEstoqueRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean emUso(long materialId) {
        return repository.existePorMaterial(materialId);
    }
}
