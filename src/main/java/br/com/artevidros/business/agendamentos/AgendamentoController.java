package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.controllers.response.ApiResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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

/** Agenda de medições e instalações (HU-20). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/agendamentos")
@PreAuthorize("hasRole('ADMIN')")
public class AgendamentoController {
    private final IAgendaService service;

    public AgendamentoController(IAgendaService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AgendamentoDTO>>> listar(
            @RequestParam(name = "incluirCancelados", defaultValue = "false") boolean incluirCancelados,
            @RequestParam(name = "de", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(name = "ate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(name = "limite", required = false) Integer limite,
            @RequestParam(name = "orcamentoId", required = false) Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Agenda carregada.",
                service.listar(de, ate, incluirCancelados, limite, orcamentoId), null));
    }

    @GetMapping("/proximos")
    public ResponseEntity<ApiResponse<List<AgendamentoDTO>>> proximos(
            @RequestParam(name = "limite", defaultValue = "3") int limite) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Próximos compromissos carregados.", service.proximos(limite), null));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AgendamentoDTO>> buscarPorId(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Compromisso encontrado.", service.buscarPorId(id), null));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AgendamentoDTO>> criar(@RequestBody AgendamentoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Compromisso marcado.", service.criar(req, logadoId()), null));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AgendamentoDTO>> atualizar(@PathVariable("id") Long id,
            @RequestBody AgendamentoRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Compromisso atualizado.", service.atualizar(id, req), null));
    }

    @PostMapping("/{id}/cancelar")
    public ResponseEntity<ApiResponse<AgendamentoDTO>> cancelar(@PathVariable("id") Long id) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Compromisso cancelado.", service.cancelar(id), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
