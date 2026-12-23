package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.services.IGenericService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Gestão de usuários (HU-04). Não existe exclusão nem edição: só criar, redefinir a senha, desativar e reativar. As
 * rotas herdadas de listagem, busca e alternar situação são sobrescritas para saber quem é o usuário logado.
 */
@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioController extends GenericController<UsuarioListaDTO> {
    private final IUsuarioService service;

    public UsuarioController(IUsuarioService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<UsuarioListaDTO> getService() {
        return service;
    }

    @Override
    @GetMapping
    public ResponseEntity<ApiResponse<List<UsuarioListaDTO>>> listar(
            @RequestParam(value = "inativos", defaultValue = "false") boolean inativos) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Usuários listados.", service.listarParaGestao(logadoId()), null));
    }

    @Override
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<UsuarioListaDTO>> buscarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(ApiResponse.ok(service.buscarParaGestao(logadoId(), id)));
    }

    @Override
    @PatchMapping("/{id}/toggle-status")
    public ResponseEntity<ApiResponse<Void>> toggleStatus(@PathVariable("id") Long id) {
        service.alternarSituacao(logadoId(), id);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<UsuarioListaDTO>> criar(@RequestBody UsuarioCriarRequest req) {
        UsuarioListaDTO dto = service.criar(logadoId(), req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Administrador " + dto.getNome() + " criado.", dto, null));
    }

    @PostMapping("/{id}/redefinir-senha")
    public ResponseEntity<ApiResponse<SenhaProvisoriaDTO>> redefinirSenha(@PathVariable("id") Long id) {
        IUsuarioService.SenhaRedefinida r = service.redefinirSenhaProvisoria(logadoId(), id);
        return ResponseEntity.ok(new ApiResponse<>(true, "Nova senha provisória gerada para " + r.nome() + ".",
                r.senha(), null));
    }

    @PostMapping("/{id}/desativar")
    public ResponseEntity<ApiResponse<UsuarioListaDTO>> desativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Usuário desativado.", service.desativar(logadoId(), id), null));
    }

    @PostMapping("/{id}/reativar")
    public ResponseEntity<ApiResponse<UsuarioListaDTO>> reativar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Usuário reativado.", service.reativar(logadoId(), id), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
