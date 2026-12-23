package br.com.artevidros.business.propostas.assinatura;

import br.com.artevidros.core.controllers.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Assinatura eletrônica da proposta (HU-14). Só captura IP e aparelho; a regra fica no serviço. */
@RestController
@RequestMapping("/api/orcamentos/{id}/assinatura")
@PreAuthorize("hasRole('ADMIN')")
public class AssinaturaController {
    private static final Pattern ENDERECO = Pattern.compile("[0-9A-Fa-f:.]{2,45}");

    private final IAssinaturaService service;

    public AssinaturaController(IAssinaturaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AssinaturaDTO>> assinar(@PathVariable("id") Long id,
            @RequestBody AssinaturaRequest req, HttpServletRequest http) {
        AssinaturaDTO dto = service.assinar(id, req, enderecoDe(http), http.getHeader("User-Agent"));
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, "Proposta assinada.", dto, null));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<AssinaturaDTO>> consultar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Assinatura encontrada.", service.consultar(id), null));
    }

    /** Primeiro endereço de X-Forwarded-For (o proxy da infra é o único caminho até a API); senão o da conexão. */
    private static String enderecoDe(HttpServletRequest http) {
        String encaminhado = http.getHeader("X-Forwarded-For");
        if (encaminhado != null) {
            String primeiro = encaminhado.split(",")[0].strip();
            if (ENDERECO.matcher(primeiro).matches()) {
                return primeiro;
            }
        }
        return http.getRemoteAddr();
    }
}
