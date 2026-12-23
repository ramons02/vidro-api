package br.com.artevidros.business.contratos;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Modelo de contrato (HU-27). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/contratos/modelo")
@PreAuthorize("hasRole('ADMIN')")
public class ModeloContratoController {
    private final IModeloContratoService service;

    public ModeloContratoController(IModeloContratoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ModeloContratoDTO>> vigente() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Modelo de contrato.", service.vigente(), null));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<ModeloContratoDTO>> salvar(@RequestBody ModeloContratoRequest req) {
        Long usuario = Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
        return ResponseEntity.ok(new ApiResponse<>(true, "Modelo salvo. Os próximos contratos usarão o texto novo.",
                service.salvar(req, usuario), null));
    }
}
