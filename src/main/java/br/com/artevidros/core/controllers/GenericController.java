package br.com.artevidros.core.controllers;

import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.dtos.BaseDTO;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Rotas comuns a todo módulo. A subclasse informa apenas o service. */
public abstract class GenericController<D extends BaseDTO> {

    protected abstract IGenericService<D> getService();

    @GetMapping
    public ResponseEntity<ApiResponse<List<D>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return ResponseEntity.ok(ApiResponse.ok(getService().listarTodos(inativos)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<D>> buscarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.ok(getService().buscarPorId(id)));
    }

    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<ApiResponse<Void>> toggleStatus(@PathVariable("id") Long id) {
        getService().toggleStatus(id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
