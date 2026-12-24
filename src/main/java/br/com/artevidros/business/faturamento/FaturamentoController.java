package br.com.artevidros.business.faturamento;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Faturamento do MEI (HU-31): só Administrador. */
@RestController
@RequestMapping("/api/faturamento")
@PreAuthorize("hasRole('ADMIN')")
public class FaturamentoController {
    private final FaturamentoService service;

    public FaturamentoController(FaturamentoService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<FaturamentoDTO>> consultar(@RequestParam(name = "ano", required = false) Integer ano) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Faturamento do ano.", service.consultar(ano), null));
    }

    @PutMapping("/limites/{ano}")
    public ResponseEntity<ApiResponse<Void>> salvarLimite(@PathVariable("ano") int ano, @RequestBody LimiteRequest req) {
        service.salvarLimite(ano, req);
        return ResponseEntity.ok(new ApiResponse<>(true, "Limite salvo.", null, null));
    }

    @GetMapping("/configuracao")
    public ResponseEntity<ApiResponse<ConfiguracaoDTO>> configuracao() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Configuração do MEI.", service.configuracao(), null));
    }

    @PutMapping("/configuracao")
    public ResponseEntity<ApiResponse<Void>> salvarConfiguracao(@RequestBody ConfiguracaoRequest req) {
        service.salvarConfiguracao(req);
        return ResponseEntity.ok(new ApiResponse<>(true, "Configuração salva.", null, null));
    }

    @GetMapping("/vendas-externas")
    public ResponseEntity<ApiResponse<List<VendaExternaDTO>>> listar(@RequestParam(name = "ano", required = false) Integer ano) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Vendas externas.", service.listar(ano), null));
    }

    @PostMapping("/vendas-externas")
    public ResponseEntity<ApiResponse<VendaExternaDTO>> registrar(@RequestBody VendaExternaRequest req) {
        Long usuario = Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Venda registrada.", service.registrar(req, usuario), null));
    }

    @PutMapping("/vendas-externas/{id}")
    public ResponseEntity<ApiResponse<VendaExternaDTO>> atualizar(@PathVariable("id") long id, @RequestBody VendaExternaRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Venda salva.", service.atualizar(id, req), null));
    }

    @DeleteMapping("/vendas-externas/{id}")
    public ResponseEntity<ApiResponse<Void>> excluir(@PathVariable("id") long id) {
        service.excluir(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Venda excluída.", null, null));
    }
}
