package br.com.artevidros.business.guiaobra;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Guia do instalador e do cliente (HU-18). Toda a regra fica no serviço; o corpo da entrega nunca é registrado. */
@RestController
@RequestMapping("/api/guia-obra")
@PreAuthorize("hasRole('ADMIN')")
public class GuiaObraController {
    private final IGuiaObraService service;

    public GuiaObraController(IGuiaObraService service) {
        this.service = service;
    }

    @GetMapping("/{orcamentoId}")
    public ResponseEntity<ApiResponse<GuiaObraDTO>> guia(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Guia carregada.", service.guia(orcamentoId), null));
    }

    @PutMapping("/{orcamentoId}/etapas/{etapaId}")
    public ResponseEntity<ApiResponse<GuiaObraDTO.EtapaAtualizada>> marcar(@PathVariable("orcamentoId") Long orcamentoId,
            @PathVariable("etapaId") Long etapaId, @RequestBody EtapaRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Etapa atualizada.",
                service.marcarEtapa(orcamentoId, etapaId, req), null));
    }

    @PostMapping("/{orcamentoId}/entrega")
    public ResponseEntity<ApiResponse<GuiaObraDTO.Entrega>> entregar(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestBody EntregaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, "Entrega registrada.",
                service.registrarEntrega(orcamentoId, req, logadoId()), null));
    }

    @GetMapping("/{orcamentoId}/entrega/assinatura")
    public ResponseEntity<byte[]> assinatura(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).cacheControl(CacheControl.noStore())
                .body(service.assinatura(orcamentoId));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
