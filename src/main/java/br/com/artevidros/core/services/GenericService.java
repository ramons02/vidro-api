package br.com.artevidros.core.services;

import br.com.artevidros.core.domains.BaseModel;
import br.com.artevidros.core.dtos.BaseDTO;
import br.com.artevidros.core.exceptions.BusinessException;
import br.com.artevidros.core.exceptions.EntidadeNaoEncontradaException;
import br.com.artevidros.core.repositories.Repository;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.springframework.dao.DuplicateKeyException;

public abstract class GenericService<T extends BaseModel, D extends BaseDTO, R extends Repository<T>>
        implements IGenericService<D> {
    protected final R repository;
    private final String entityName;

    protected GenericService(R repository, String entityName) {
        this.repository = repository;
        this.entityName = entityName;
    }

    protected abstract D toDTO(T model);

    /** Nome da constraint única no banco e a mensagem exibida. O módulo sobrescreve quando tiver alguma. */
    protected Map<String, String> mensagensDeDuplicidade() {
        return Map.of();
    }

    @Override
    public List<D> listarTodos() {
        return listarTodos(false);
    }

    @Override
    public List<D> listarTodos(boolean incluirInativos) {
        List<T> lista = incluirInativos ? repository.listarTodosIncluindoInativos() : repository.listarTodos();
        return lista.stream().map(this::toDTO).toList();
    }

    @Override
    public D buscarPorId(Long id) {
        return toDTO(buscarModelOuFalhar(id));
    }

    @Override
    public void toggleStatus(Long id) {
        buscarModelOuFalhar(id);
        repository.toggleStatus(id);
    }

    @Override
    public void deletar(Long id) {
        buscarModelOuFalhar(id);
        repository.deletar(id);
    }

    protected T buscarModelOuFalhar(Long id) {
        return repository.buscarPorId(id).orElseThrow(() -> new EntidadeNaoEncontradaException(entityName, id));
    }

    protected <X> X executarComTratamentoDuplicidade(Supplier<X> acao) {
        try {
            return acao.get();
        } catch (DuplicateKeyException e) {
            String erro = String.valueOf(e.getMessage());
            throw new BusinessException(mensagensDeDuplicidade().entrySet().stream()
                    .filter(m -> erro.contains("\"" + m.getKey() + "\""))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse("Já existe um registro com estes dados."));
        }
    }

    protected void executarComTratamentoDuplicidade(Runnable acao) {
        executarComTratamentoDuplicidade(() -> {
            acao.run();
            return null;
        });
    }
}
