package br.com.artevidros.business.orcamentos;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
    private final IListagemOrcamentoService listagem;
    private final IDecisaoService decisao;

    public OrcamentoController(IOrcamentoService service, IListagemOrcamentoService listagem, IDecisaoService decisao) {
        this.service = service;
        this.listagem = listagem;
        this.decisao = decisao;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PaginaDTO<OrcamentoResumoDTO>>> listar(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "busca", required = false) String busca,
            @RequestParam(name = "pagina", required = false) Integer pagina,
            @RequestParam(name = "tamanho", required = false) Integer tamanho) {
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", listagem.listar(status, busca, pagina, tamanho), null));
    }

    @PostMapping("/{id}/aprovar")
    public ResponseEntity<ApiResponse<OrcamentoResumoDTO>> aprovar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Orçamento aprovado.", decisao.aprovar(id, logadoId()), null));
    }

    @PostMapping("/{id}/recusar")
    public ResponseEntity<ApiResponse<OrcamentoResumoDTO>> recusar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Orçamento recusado.", decisao.recusar(id, logadoId()), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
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

    /** Data de conclusão da obra (HU-30): só em orçamento Aprovado; nula apaga. */
    @PutMapping("/{id}/conclusao")
    public ResponseEntity<ApiResponse<OrcamentoDTO>> concluir(@PathVariable("id") Long id,
            @RequestBody ConclusaoRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Data de conclusão salva.",
                service.definirConclusao(id, req.dataConclusao()), null));
    }

    public record ConclusaoRequest(String dataConclusao) {}

    /** Pedido de nota fiscal (HU-29): vale em qualquer situação menos Recusado e não altera valores. */
    @PutMapping("/{id}/nota")
    public ResponseEntity<ApiResponse<OrcamentoDTO>> solicitarNota(@PathVariable("id") Long id,
            @RequestBody NotaRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Solicitação de nota salva.",
                service.definirSolicitarNf(id, req.solicitarNf()), null));
    }

    public record NotaRequest(Boolean solicitarNf) {}

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<OrcamentoDTO>> salvar(@PathVariable("id") Long id,
            @RequestBody OrcamentoRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Orçamento salvo.", service.salvar(id, req), null));
    }
}
