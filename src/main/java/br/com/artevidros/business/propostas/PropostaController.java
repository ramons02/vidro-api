package br.com.artevidros.business.propostas;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Proposta em PDF e envio por WhatsApp (HU-13). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/orcamentos/{id}")
@PreAuthorize("hasRole('ADMIN')")
public class PropostaController {
    private final IPropostaService service;

    public PropostaController(IPropostaService service) {
        this.service = service;
    }

    @GetMapping("/proposta")
    public ResponseEntity<ApiResponse<PropostaDTO>> proposta(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Proposta encontrada.", service.proposta(id), null));
    }

    @GetMapping("/proposta.pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable("id") Long id) {
        IPropostaService.Arquivo a = service.pdf(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + a.nome() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(a.bytes());
    }

    @PostMapping("/enviar")
    public ResponseEntity<ApiResponse<EnvioDTO>> enviar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Proposta pronta para envio.", service.enviar(id), null));
    }
}
