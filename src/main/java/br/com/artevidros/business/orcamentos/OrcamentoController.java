package br.com.artevidros.business.orcamentos;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Orçamentos com itens de vidro (HU-11). Não herda as rotas genéricas de inativar ou excluir: a saída de um orçamento
 * da lista passa pelo status (HUs 13 e 15).
 */
@RestController
@RequestMapping("/api/orcamentos")
@PreAuthorize("hasRole('ADMIN')")
public class OrcamentoController {
    private final IOrcamentoService service;

    public OrcamentoController(IOrcamentoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<OrcamentoDTO>> criar(@RequestBody OrcamentoRequest req) {
        IOrcamentoService.ResultadoCriacao r = service.criar(req);
        if (r.criado()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ApiResponse<>(true, "Orçamento criado.", r.orcamento(), null));
        }
        return ResponseEntity.ok(new ApiResponse<>(true, "Orçamento já sincronizado.", r.orcamento(), null));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<OrcamentoDTO>> buscarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Orçamento encontrado.", service.buscarPorId(id), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<OrcamentoDTO>> salvar(@PathVariable("id") Long id,
            @RequestBody OrcamentoRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Orçamento salvo.", service.salvar(id, req), null));
    }
}
