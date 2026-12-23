package br.com.artevidros.business.planocorte;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Parâmetros de corte (HU-17). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/parametros-producao")
@PreAuthorize("hasRole('ADMIN')")
public class ParametrosProducaoController {
    private final IParametrosProducaoService service;

    public ParametrosProducaoController(IParametrosProducaoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ParametrosProducaoDTO>> buscar() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Parâmetros de corte.", service.buscar(), null));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ParametrosProducaoDTO>> salvar(@RequestBody ParametrosProducaoRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Parâmetros de corte salvos.", service.salvar(req), null));
    }
}
