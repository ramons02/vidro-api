package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Sincronização do uso offline (HU-22): base do aparelho e envio das operações da fila. */
@RestController
@RequestMapping("/api/sincronizacao")
@PreAuthorize("hasRole('ADMIN')")
public class SincronizacaoController {
    private final IBaseSincronizacaoService base;
    private final ISincronizacaoService sincronizacao;

    public SincronizacaoController(IBaseSincronizacaoService base, ISincronizacaoService sincronizacao) {
        this.base = base;
        this.sincronizacao = sincronizacao;
    }

    @GetMapping("/base")
    public ResponseEntity<ApiResponse<BaseSincronizacaoDTO>> base(
            @RequestParam(name = "desde", required = false) String desde,
            @RequestParam(name = "dispositivoId", required = false) String dispositivoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Base de sincronização.", base.montar(desde, dispositivoId), null));
    }

    @PostMapping("/operacoes")
    public ResponseEntity<ApiResponse<List<ResultadoOperacaoDTO>>> operacoes(@RequestBody OperacoesRequest pedido) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Sincronização concluída.", sincronizacao.processar(pedido), null));
    }
}
