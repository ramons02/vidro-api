package br.com.artevidros.business.cores;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cores de alumínio para a esquadria (HU-12), somente leitura. */
@RestController
@RequestMapping("/api/cores-aluminio")
@PreAuthorize("hasRole('ADMIN')")
public class CorAluminioController {
    private final ICorAluminioService service;

    public CorAluminioController(ICorAluminioService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CorAluminioDTO>>> listar() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Cores listadas.", service.listarAtivas(), null));
    }
}
