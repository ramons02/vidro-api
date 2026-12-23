package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Linhas de alumínio (HU-07). Não há exclusão: a linha só muda de situação. */
@RestController
@RequestMapping("/api/linhas-aluminio")
@PreAuthorize("hasRole('ADMIN')")
public class LinhaAluminioController extends GenericController<LinhaAluminioDTO> {
    private final ILinhaAluminioService service;

    public LinhaAluminioController(ILinhaAluminioService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<LinhaAluminioDTO> getService() {
        return service;
    }

    /** Rota herdada com o parâmetro {@code inativos}; a lista do contrato usa {@code somenteAtivas}. */
    @Override
    @GetMapping(params = "inativos")
    public ResponseEntity<ApiResponse<List<LinhaAluminioDTO>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return listarLinhas(!inativos);
    }

    @GetMapping(params = "!inativos")
    public ResponseEntity<ApiResponse<List<LinhaAluminioDTO>>> listarLinhas(
            @RequestParam(value = "somenteAtivas", defaultValue = "false") boolean somenteAtivas) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Linhas listadas.", service.listar(somenteAtivas), null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LinhaAluminioDTO>> cadastrar(@RequestBody LinhaAluminioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Linha cadastrada.", service.cadastrar(req), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<LinhaAluminioDTO>> atualizar(@PathVariable("id") Long id,
            @RequestBody LinhaAluminioRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Linha atualizada.", service.atualizar(id, req), null));
    }

    @Override
    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<ApiResponse<Void>> toggleStatus(@PathVariable("id") Long id) {
        LinhaAluminioDTO linha = service.alternarSituacao(id);
        return ResponseEntity.ok(new ApiResponse<>(true, linha.isAtivo() ? "Linha reativada." : "Linha inativada.", null, null));
    }
}
