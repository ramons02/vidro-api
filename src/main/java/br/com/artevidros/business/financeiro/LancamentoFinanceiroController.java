package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lançamentos de receita e despesa por obra (HU-19). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/lancamentos")
@PreAuthorize("hasRole('ADMIN')")
public class LancamentoFinanceiroController extends GenericController<LancamentoFinanceiroDTO> {
    private final ILancamentoFinanceiroService service;

    public LancamentoFinanceiroController(ILancamentoFinanceiroService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<LancamentoFinanceiroDTO> getService() {
        return service;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LancamentoFinanceiroDTO>> criar(@RequestBody LancamentoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Lançamento salvo.", service.criar(req, logadoId()), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<LancamentoFinanceiroDTO>> atualizar(@PathVariable("id") Long id,
            @RequestBody LancamentoRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Lançamento atualizado.", service.atualizar(id, req), null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> excluir(@PathVariable("id") Long id) {
        service.excluir(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Lançamento excluído.", null, null));
    }

    @PostMapping("/parcelas-padrao")
    public ResponseEntity<ApiResponse<List<LancamentoFinanceiroDTO>>> parcelasPadrao(
            @RequestBody ParcelasPadraoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Parcelas geradas.", service.gerarParcelas(req, logadoId()), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
