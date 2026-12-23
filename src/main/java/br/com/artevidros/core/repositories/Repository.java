package br.com.artevidros.core.repositories;

import br.com.artevidros.core.domains.BaseModel;
import java.util.List;
import java.util.Optional;

public interface Repository<T extends BaseModel> {
    Optional<T> buscarPorId(Long id);

    List<T> listarTodos();

    List<T> listarTodosIncluindoInativos();

    T salvar(T model);

    void atualizar(T model);

    void deletar(Long id);

    void toggleStatus(Long id);
}
