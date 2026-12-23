package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro de fornecedores (HU-21). */
@RestController
@RequestMapping("/api/fornecedores")
@PreAuthorize("hasRole('ADMIN')")
public class FornecedorController extends GenericController<FornecedorDTO> {
    private final IFornecedorService service;

    public FornecedorController(IFornecedorService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<FornecedorDTO> getService() {
        return service;
    }

    /** Rota herdada com o parâmetro {@code inativos}; a lista do contrato usa {@code busca}, {@code categoria} e {@code incluirInativos}. */
    @Override
    @GetMapping(params = "inativos")
    public ResponseEntity<ApiResponse<List<FornecedorDTO>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return buscar(null, null, inativos);
    }

    @GetMapping(params = "!inativos")
    public ResponseEntity<ApiResponse<List<FornecedorDTO>>> buscar(
            @RequestParam(value = "busca", required = false) String busca,
            @RequestParam(value = "categoria", required = false) String categoria,
            @RequestParam(value = "incluirInativos", defaultValue = "false") boolean incluirInativos) {
        List<FornecedorDTO> lista = service.buscar(busca, categoria, incluirInativos);
        String mensagem = lista.isEmpty() ? "Nenhum fornecedor cadastrado." : "Fornecedores listados.";
        return ResponseEntity.ok(new ApiResponse<>(true, mensagem, lista, null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FornecedorDTO>> cadastrar(@RequestBody FornecedorRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Fornecedor cadastrado.", service.cadastrar(req), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FornecedorDTO>> atualizar(@PathVariable("id") Long id,
            @RequestBody FornecedorRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Fornecedor atualizado.", service.atualizar(id, req), null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> remover(@PathVariable("id") Long id) {
        service.remover(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Fornecedor removido.", null, null));
    }

    @PatchMapping("/{id}/inativar")
    public ResponseEntity<ApiResponse<FornecedorDTO>> inativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Fornecedor inativado.", service.inativar(id), null));
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<ApiResponse<FornecedorDTO>> reativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Fornecedor reativado.", service.reativar(id), null));
    }
}
