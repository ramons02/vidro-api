package br.com.artevidros.business.estoque;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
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

/** Controle de estoque (HU-25). Movimentos não têm rota de edição nem de exclusão. */
@RestController
@RequestMapping("/api/estoque")
@PreAuthorize("hasRole('ADMIN')")
public class EstoqueController extends GenericController<EstoqueItemDTO> {
    private final IEstoqueService service;

    public EstoqueController(IEstoqueService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<EstoqueItemDTO> getService() {
        return service;
    }

    /** Rota herdada, mais específica: vale quando não há {@code busca} nem {@code somenteBaixos}. */
    @Override
    @GetMapping(params = {"!busca", "!somenteBaixos"})
    public ResponseEntity<ApiResponse<List<EstoqueItemDTO>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return buscar(null, false, inativos);
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<EstoqueItemDTO>>> buscar(
            @RequestParam(value = "busca", required = false) String busca,
            @RequestParam(value = "somenteBaixos", defaultValue = "false") boolean somenteBaixos,
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        List<EstoqueItemDTO> lista = service.buscar(busca, somenteBaixos, inativos);
        String mensagem = lista.isEmpty() ? "Nenhum item no estoque." : "Estoque listado.";
        return ResponseEntity.ok(new ApiResponse<>(true, mensagem, lista, null));
    }

    @GetMapping("/resumo")
    public ResponseEntity<ApiResponse<ResumoEstoqueDTO>> resumo() {
        return ResponseEntity.ok(new ApiResponse<>(true, "Resumo do estoque.", service.resumo(), null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<EstoqueItemDTO>> adicionar(@RequestBody EstoqueItemRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Item adicionado ao estoque.", service.adicionar(req), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<EstoqueItemDTO>> alterarMinimo(@PathVariable("id") Long id,
            @RequestBody EstoqueItemRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Item atualizado.", service.alterarMinimo(id, req), null));
    }

    @PostMapping("/{id}/movimentos")
    public ResponseEntity<ApiResponse<EstoqueItemDTO>> registrar(@PathVariable("id") Long id,
            @RequestBody MovimentoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, "Movimento registrado.",
                service.registrarMovimento(id, req, logadoId()), null));
    }

    @GetMapping("/{id}/movimentos")
    public ResponseEntity<ApiResponse<List<MovimentoDTO>>> historico(@PathVariable("id") Long id,
            @RequestParam(value = "pagina", defaultValue = "1") int pagina,
            @RequestParam(value = "tamanho", defaultValue = "50") int tamanho) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Histórico do item.", service.historico(id, pagina, tamanho), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
