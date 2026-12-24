package br.com.artevidros.business.clientes;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Cadastro de clientes (HU-05). */
@RestController
@RequestMapping("/api/clientes")
@PreAuthorize("hasRole('ADMIN')")
public class ClienteController extends GenericController<ClienteDTO> {
    private final IClienteService service;

    public ClienteController(IClienteService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<ClienteDTO> getService() {
        return service;
    }

    /** Lista de todos os clientes, sem filtro. A busca com termo é por POST, para o termo não ir na URL (FR-006). */
    @Override
    @GetMapping(params = "inativos")
    public ResponseEntity<ApiResponse<List<ClienteDTO>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return lista(null, inativos);
    }

    @GetMapping(params = {"!inativos", "!busca"})
    public ResponseEntity<ApiResponse<List<ClienteDTO>>> listarTodos(
            @RequestParam(value = "incluirDesativados", defaultValue = "false") boolean incluirDesativados) {
        return lista(null, incluirDesativados);
    }

    /** A busca por GET foi substituída por {@code POST /api/clientes/busca}; responde 410 por uma versão (HU-32, D5). */
    @GetMapping(params = "busca")
    public ResponseEntity<ApiResponse<Void>> buscaAntiga() {
        return ResponseEntity.status(HttpStatus.GONE).body(ApiResponse.erro("Use a busca por POST."));
    }

    @PostMapping("/busca")
    public ResponseEntity<ApiResponse<List<ClienteDTO>>> buscar(@RequestBody BuscaClienteRequest req) {
        return lista(req == null ? null : req.termo(), req != null && req.comDesativados());
    }

    private ResponseEntity<ApiResponse<List<ClienteDTO>>> lista(String busca, boolean incluirDesativados) {
        List<ClienteDTO> lista = service.buscar(busca, incluirDesativados);
        String mensagem = lista.isEmpty() ? "Nenhum cliente encontrado." : "Clientes listados.";
        return ResponseEntity.ok(new ApiResponse<>(true, mensagem, lista, null));
    }

    @GetMapping("/{id}/documento")
    public ResponseEntity<ApiResponse<Map<String, String>>> documento(@PathVariable("id") Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new ApiResponse<>(true, "Documento do cliente.", Map.of("documento", service.documento(id)), null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ClienteDTO>> cadastrar(@RequestBody ClienteRequest req) {
        IClienteService.ResultadoCadastro r = service.cadastrar(req);
        if (r.criado()) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new ApiResponse<>(true, "Cliente cadastrado.", r.cliente(), null));
        }
        return ResponseEntity.ok(new ApiResponse<>(true, "Cliente já cadastrado.", r.cliente(), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ClienteDTO>> atualizar(@PathVariable("id") Long id, @RequestBody ClienteRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Cliente atualizado.", service.atualizar(id, req), null));
    }

    @PostMapping("/{id}/desativar")
    public ResponseEntity<ApiResponse<ClienteDTO>> desativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Cliente desativado.", service.desativar(id), null));
    }

    @PostMapping("/{id}/reativar")
    public ResponseEntity<ApiResponse<ClienteDTO>> reativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Cliente reativado.", service.reativar(id), null));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> remover(@PathVariable("id") Long id) {
        service.remover(id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Cliente removido.", null, null));
    }

    @GetMapping("/{id}/historico")
    public ResponseEntity<ApiResponse<List<HistoricoItemDTO>>> historico(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Histórico do cliente.", service.historico(id), null));
    }
}
