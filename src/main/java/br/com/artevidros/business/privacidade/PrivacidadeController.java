package br.com.artevidros.business.privacidade;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Privacidade e direitos do titular (HU-32, LGPD). Só Administrador; nunca em cache. */
@RestController
@RequestMapping("/api")
@PreAuthorize("hasRole('ADMIN')")
public class PrivacidadeController {
    private final IPrivacidadeService service;

    public PrivacidadeController(IPrivacidadeService service) {
        this.service = service;
    }

    @GetMapping("/privacidade/situacao")
    public ResponseEntity<ApiResponse<SituacaoPrivacidadeDTO>> situacao() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Situação da proteção dos dados.", service.situacao(), null));
    }

    @GetMapping("/privacidade/solicitacoes")
    public ResponseEntity<ApiResponse<List<SolicitacaoDTO>>> solicitacoes() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Solicitações listadas.", service.solicitacoes(), null));
    }

    @PostMapping("/privacidade/solicitacoes")
    public ResponseEntity<ApiResponse<SolicitacaoDTO>> registrar(@RequestBody SolicitacaoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Solicitação registrada.", service.registrar(req, usuarioLogado()), null));
    }

    @GetMapping("/{tipo}/{id}/dados-do-titular")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dadosDoTitular(@PathVariable("tipo") String tipo,
            @PathVariable("id") Long id, @RequestParam(value = "formato", required = false) String formato) {
        var resposta = ResponseEntity.ok().cacheControl(CacheControl.noStore());
        if ("arquivo".equals(formato)) {
            resposta.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dados-do-titular.json\"");
        }
        return resposta.body(new ApiResponse<>(true, "Dados do titular.", service.dadosDoTitular(tipo, id), null));
    }

    @PostMapping("/{tipo}/{id}/eliminacao")
    public ResponseEntity<ApiResponse<EliminacaoDTO>> eliminar(@PathVariable("tipo") String tipo, @PathVariable("id") Long id,
            @RequestBody EliminacaoRequest req) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ApiResponse<>(true, "Pedido de eliminação atendido.", service.eliminar(tipo, id, req, usuarioLogado()),
                        null));
    }

    private static long usuarioLogado() {
        return Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
