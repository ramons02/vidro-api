package br.com.artevidros.business.planocorte;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Plano de corte (HU-17). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/plano-corte")
@PreAuthorize("hasRole('ADMIN')")
public class PlanoCorteController {
    private final IPlanoCorteService service;

    public PlanoCorteController(IPlanoCorteService service) {
        this.service = service;
    }

    @GetMapping("/{orcamentoId}")
    public ResponseEntity<ApiResponse<PlanoCorteDTO>> plano(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Plano de corte calculado.", service.plano(orcamentoId), null));
    }

    @PostMapping("/{orcamentoId}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable("orcamentoId") Long orcamentoId) {
        IPlanoCorteService.Arquivo a = service.pdf(orcamentoId);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.nome() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(a.bytes());
    }

    @PostMapping("/{orcamentoId}/envios")
    public ResponseEntity<ApiResponse<PlanoCorteDTO.Envio>> registrarEnvio(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, "Envio registrado.",
                service.registrarEnvio(orcamentoId, logadoId()), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
