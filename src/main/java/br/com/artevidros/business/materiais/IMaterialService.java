package br.com.artevidros.business.materiais;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface IMaterialService extends IGenericService<MaterialDTO> {

    /** Lista ordenada por nome; {@code busca} filtra por parte do nome (sem acento nem caixa). */
    List<MaterialDTO> buscar(String busca, String categoria, boolean incluirInativos);

    MaterialDTO cadastrar(MaterialRequest req);

    /** Edita; grava a data do preço só se o preço mudou; em material em uso só nome e preço podem mudar. */
    MaterialDTO atualizar(Long id, MaterialRequest req);

    MaterialDTO inativar(Long id);

    MaterialDTO reativar(Long id);

    /** Remoção definitiva; recusada (409) quando algum módulo informa uso. */
    void remover(Long id);
}
