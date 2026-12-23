package br.com.artevidros.core.services;

import br.com.artevidros.core.dtos.BaseDTO;
import java.util.List;

public interface IGenericService<D extends BaseDTO> {
    List<D> listarTodos();

    List<D> listarTodos(boolean incluirInativos);

    D buscarPorId(Long id);

    void toggleStatus(Long id);

    void deletar(Long id);
}
