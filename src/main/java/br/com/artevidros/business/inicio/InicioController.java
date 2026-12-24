package br.com.artevidros.business.inicio;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tela Início (HU-23): um único resumo. Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/inicio")
@PreAuthorize("hasRole('ADMIN')")
public class InicioController {
    private final IInicioService service;

    public InicioController(IInicioService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<InicioDTO>> resumo() {
        Long usuarioId = Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
        return ResponseEntity.ok(new ApiResponse<>(true, "Resumo carregado.", service.resumo(usuarioId), null));
    }
}
