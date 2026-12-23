package br.com.artevidros.business.materiais;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.util.List;

public interface IMaterialRepository extends IGenericRepository<MaterialModel> {

    /** Lista ordenada pelo nome sem acento; {@code termo} (já normalizado) e {@code categoria} são opcionais. */
    List<MaterialModel> buscar(String termo, CategoriaMaterial categoria, boolean incluirInativos);

    void definirAtivo(Long id, boolean ativo);

    /** Apaga a linha de fato (remoção definitiva). */
    void apagar(Long id);
}
