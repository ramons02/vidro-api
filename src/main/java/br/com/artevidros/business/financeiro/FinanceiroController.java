package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Resumo e obras do financeiro (HU-19). Toda a regra fica no serviço; nenhum dado do cliente vai para o log. */
@RestController
@RequestMapping("/api/financeiro")
@PreAuthorize("hasRole('ADMIN')")
public class FinanceiroController {
    private final FinanceiroResumoService service;

    public FinanceiroController(FinanceiroResumoService service) {
        this.service = service;
    }

    @GetMapping("/resumo")
    public ResponseEntity<ApiResponse<ResumoFinanceiroDTO>> resumo(@RequestParam(value = "de", required = false) String de,
            @RequestParam(value = "ate", required = false) String ate) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Resumo financeiro calculado.", service.resumo(de, ate), null));
    }

    @GetMapping("/obras")
    public ResponseEntity<ApiResponse<List<ObraDTO>>> obras() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Obras listadas.", service.obras(), null));
    }

    @GetMapping("/obras/{orcamentoId}")
    public ResponseEntity<ApiResponse<ObraDTO.Detalhe>> obra(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Obra carregada.", service.obra(orcamentoId), null));
    }
}
