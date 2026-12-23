package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Biblioteca de tipologias (HU-08) e cadastro das próprias (HU-09). Não há edição: sem {@code PUT}. */
@RestController
@RequestMapping("/api/tipologias")
@PreAuthorize("hasRole('ADMIN')")
public class TipologiaController extends GenericController<TipologiaDTO> {
    private final ITipologiaService service;

    public TipologiaController(ITipologiaService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<TipologiaDTO> getService() {
        return service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<TipologiaDTO>> cadastrar(@RequestBody TipologiaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Tipologia cadastrada.", service.cadastrar(req), null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> excluir(@PathVariable("id") Long id) {
        service.excluir(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Tipologia excluída.", null, null));
    }
}
