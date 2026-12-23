package br.com.artevidros.business.projetotempera;

import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Projeto para têmpera (HU-16). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/projeto-tempera")
@PreAuthorize("hasRole('ADMIN')")
public class ProjetoTemperaController {
    private final IProjetoTemperaService service;

    public ProjetoTemperaController(IProjetoTemperaService service) {
        this.service = service;
    }

    @GetMapping("/{orcamentoId}")
    public ResponseEntity<ApiResponse<ProjetoTemperaDTO>> projeto(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Projeto para têmpera calculado.",
                service.projeto(orcamentoId), null));
    }

    @PutMapping("/{orcamentoId}/itens/{itemId}")
    public ResponseEntity<ApiResponse<ProjetoTemperaDTO.Peca>> salvarItem(@PathVariable("orcamentoId") Long orcamentoId,
            @PathVariable("itemId") Long itemId, @RequestBody ProjetoTemperaItemRequest req) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Dados do vidro salvos.",
                service.salvarItem(orcamentoId, itemId, req), null));
    }

    @PostMapping("/{orcamentoId}/atualizar-folgas")
    public ResponseEntity<ApiResponse<ProjetoTemperaDTO>> atualizarFolgas(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "Folgas atualizadas.",
                service.atualizarFolgas(orcamentoId), null));
    }

    @PostMapping("/{orcamentoId}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestBody FornecedorTemperaRequest req) {
        IProjetoTemperaService.Arquivo a = service.pdf(orcamentoId, req.fornecedorId());
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.nome() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(a.bytes());
    }

    @PostMapping("/{orcamentoId}/envios")
    public ResponseEntity<ApiResponse<ProjetoTemperaDTO.Envio>> registrarEnvio(
            @PathVariable("orcamentoId") Long orcamentoId, @RequestBody EnvioTemperaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(true, "Envio registrado.",
                service.registrarEnvio(orcamentoId, req, logadoId()), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
