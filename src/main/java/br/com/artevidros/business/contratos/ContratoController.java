package br.com.artevidros.business.contratos;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Contratos (HU-27). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/contratos")
@PreAuthorize("hasRole('ADMIN')")
public class ContratoController {
    private final IContratoService service;

    public ContratoController(IContratoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ContratoDTO>> gerar(@RequestBody ContratoRequest req) {
        Long usuario = Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Contrato gerado.", service.gerar(req, usuario), null));
    }

    @GetMapping("/orcamento/{orcamentoId}")
    public ResponseEntity<ApiResponse<ContratoDTO>> vigente(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Contrato do orçamento.", service.vigentePorOrcamento(orcamentoId), null));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable("id") Long id) {
        IContratoService.Arquivo a = service.pdf(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.nome() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(a.bytes());
    }
}
