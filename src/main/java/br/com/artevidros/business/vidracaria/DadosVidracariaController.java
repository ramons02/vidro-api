package br.com.artevidros.business.vidracaria;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro único da vidraçaria (HU-30): só leitura e gravação do registro. */
@RestController
@RequestMapping("/api/vidracaria")
@PreAuthorize("hasRole('ADMIN')")
public class DadosVidracariaController {
    private final DadosVidracariaService service;

    public DadosVidracariaController(DadosVidracariaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<DadosVidracariaDTO>> buscar() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Dados da vidraçaria.", service.buscar().orElse(null), null));
    }

    @PutMapping
    public ResponseEntity<ApiResponse<DadosVidracariaDTO>> salvar(@RequestBody DadosVidracariaRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Dados salvos.", service.salvar(req), null));
    }
}
