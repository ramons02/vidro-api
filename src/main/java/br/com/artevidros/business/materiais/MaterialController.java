package br.com.artevidros.business.materiais;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro de materiais e preços (HU-06). */
@RestController
@RequestMapping("/api/materiais")
@PreAuthorize("hasRole('ADMIN')")
public class MaterialController extends GenericController<MaterialDTO> {
    private final IMaterialService service;

    public MaterialController(IMaterialService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<MaterialDTO> getService() {
        return service;
    }

    /** Rota herdada com o parâmetro {@code inativos}; a lista do contrato usa {@code busca}, {@code categoria} e {@code incluirInativos}. */
    @Override
    @GetMapping(params = "inativos")
    public ResponseEntity<ApiResponse<List<MaterialDTO>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return buscar(null, null, inativos);
    }

    @GetMapping(params = "!inativos")
    public ResponseEntity<ApiResponse<List<MaterialDTO>>> buscar(
            @RequestParam(value = "busca", required = false) String busca,
            @RequestParam(value = "categoria", required = false) String categoria,
            @RequestParam(value = "incluirInativos", defaultValue = "false") boolean incluirInativos) {
        List<MaterialDTO> lista = service.buscar(busca, categoria, incluirInativos);
        String mensagem = lista.isEmpty() ? "Nenhum material encontrado." : "Materiais listados.";
        return ResponseEntity.ok(new ApiResponse<>(true, mensagem, lista, null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<MaterialDTO>> cadastrar(@RequestBody MaterialRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Material cadastrado.", service.cadastrar(req), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<MaterialDTO>> atualizar(@PathVariable("id") Long id, @RequestBody MaterialRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Material atualizado.", service.atualizar(id, req), null));
    }

    @PostMapping("/{id}/inativar")
    public ResponseEntity<ApiResponse<MaterialDTO>> inativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Material inativado.", service.inativar(id), null));
    }

    @PostMapping("/{id}/reativar")
    public ResponseEntity<ApiResponse<MaterialDTO>> reativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Material reativado.", service.reativar(id), null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> remover(@PathVariable("id") Long id) {
        service.remover(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Material removido.", null, null));
    }
}
