package br.com.artevidros.business.propostas.publico;

import br.com.artevidros.business.propostas.IPropostaService;
import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Única rota pública das propostas (HU-13): o cliente abre o PDF pelo link recebido, sem login. Sem
 * {@code @PreAuthorize} de propósito (listado em PUBLICOS no ControllersProtegidosTest). Token inexistente, expirado
 * ou revogado recebe sempre o mesmo 404, e o token não é registrado em log.
 */
@RestController
@RequestMapping("/api/publico/propostas")
public class PropostaPublicaController {
    static final String MSG_NAO_ENCONTRADA = "Proposta não encontrada ou expirada.";

    private final IPropostaService service;

    public PropostaPublicaController(IPropostaService service) {
        this.service = service;
    }

    @GetMapping("/{token}")
    public ResponseEntity<?> pdf(@PathVariable("token") String token) {
        return service.pdfPublico(token)
                .<ResponseEntity<?>>map(a -> ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + a.nome() + "\"")
                        .header(HttpHeaders.CACHE_CONTROL, "no-store").header("X-Robots-Tag", "noindex").body(a.bytes()))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).contentType(MediaType.APPLICATION_JSON)
                        .header(HttpHeaders.CACHE_CONTROL, "no-store").header("X-Robots-Tag", "noindex")
                        .body(ApiResponse.erro(MSG_NAO_ENCONTRADA)));
    }
}
