package br.com.artevidros.business.projeto3d;

import br.com.artevidros.business.projeto3d.dto.Projeto3dPublicoDTO;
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
 * Rotas públicas do projeto 3D (duas leituras) (HU-28): o cliente abre o link ou o QR Code sem login, e vê a foto do local quando houver posição salva. Sem {@code @PreAuthorize} de propósito
 * (listado em PUBLICOS no ControllersProtegidosTest). Token inexistente, desativado ou malformado recebe sempre o mesmo
 * 404, e o token não é registrado em log. Nada de cookie, cache ou indexação.
 */
@RestController
@RequestMapping("/api/publico/projeto-3d")
public class Projeto3dPublicoController {
    static final String MSG_INVALIDO = "Link inválido ou expirado.";

    private final IProjeto3dService service;

    public Projeto3dPublicoController(IProjeto3dService service) {
        this.service = service;
    }

    @GetMapping("/{token}")
    public ResponseEntity<ApiResponse<Projeto3dPublicoDTO>> projeto(@PathVariable("token") String token) {
        return service.publico(token)
                .map(d -> resposta(HttpStatus.OK, new ApiResponse<>(true, "Projeto 3D.", d, null)))
                .orElseGet(() -> resposta(HttpStatus.NOT_FOUND, ApiResponse.erro(MSG_INVALIDO)));
    }

    @GetMapping("/{token}/foto")
    public ResponseEntity<?> foto(@PathVariable("token") String token) {
        return service.fotoPublica(token)
                .<ResponseEntity<?>>map(f -> ResponseEntity.ok().contentType(MediaType.parseMediaType(f.tipo()))
                        .header(HttpHeaders.CACHE_CONTROL, "no-store").header("X-Robots-Tag", "noindex")
                        .header("Referrer-Policy", "no-referrer").body(f.bytes()))
                .orElseGet(() -> resposta(HttpStatus.NOT_FOUND, ApiResponse.erro(MSG_INVALIDO)));
    }

    private static ResponseEntity<ApiResponse<Projeto3dPublicoDTO>> resposta(HttpStatus status,
            ApiResponse<Projeto3dPublicoDTO> corpo) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.CACHE_CONTROL, "no-store").header("X-Robots-Tag", "noindex")
                .header("Referrer-Policy", "no-referrer").body(corpo);
    }
}
