package br.com.artevidros.business.recibos;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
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

/** Recibos (HU-27). Sem rota de edição: recibo emitido não muda, só se cancela. */
@RestController
@RequestMapping("/api/recibos")
@PreAuthorize("hasRole('ADMIN')")
public class ReciboController extends GenericController<ReciboDTO> {
    private final IReciboService service;

    public ReciboController(IReciboService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<ReciboDTO> getService() {
        return service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ReciboDTO>> gerar(@RequestBody ReciboRequest req) {
        Long usuario = Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Recibo gerado.", service.gerar(req, usuario), null));
    }

    @GetMapping("/orcamento/{orcamentoId}")
    public ResponseEntity<ApiResponse<ResumoRecibosDTO>> resumo(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Recibos do orçamento.", service.resumo(orcamentoId), null));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable("id") Long id) {
        IReciboService.Arquivo a = service.pdf(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.nome() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(a.bytes());
    }
}
