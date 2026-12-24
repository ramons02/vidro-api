package br.com.artevidros.business.projeto3d;

import br.com.artevidros.business.projeto3d.dto.EstadoProjeto3dDTO;
import br.com.artevidros.business.projeto3d.dto.Projeto3dLinkDTO;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Área administrativa do projeto 3D (HU-28): estado, link, QR Code, desativar e renovar. */
@RestController
@RequestMapping("/api/projeto-3d")
@PreAuthorize("hasRole('ADMIN')")
public class Projeto3dController {
    private final IProjeto3dService service;

    public Projeto3dController(IProjeto3dService service) {
        this.service = service;
    }

    @GetMapping("/orcamento/{orcamentoId}")
    public ResponseEntity<ApiResponse<EstadoProjeto3dDTO>> estado(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", service.estado(orcamentoId), null));
    }

    @PostMapping("/orcamento/{orcamentoId}/link")
    public ResponseEntity<ApiResponse<Projeto3dLinkDTO>> link(@PathVariable("orcamentoId") Long orcamentoId) {
        IProjeto3dService.ResultadoLink r = service.obterOuCriar(orcamentoId, logadoId());
        return ResponseEntity.status(r.criado() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(new ApiResponse<>(true, r.criado() ? "Link 3D criado." : "Link 3D disponível.", r.link(), null));
    }

    @GetMapping("/orcamento/{orcamentoId}/qrcode")
    public ResponseEntity<byte[]> qrCode(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestParam(name = "tamanho", required = false) Integer tamanho) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(service.qrCodePng(orcamentoId, tamanho, logadoId()));
    }

    @PostMapping("/orcamento/{orcamentoId}/desativar")
    public ResponseEntity<ApiResponse<Void>> desativar(@PathVariable("orcamentoId") Long orcamentoId) {
        service.desativar(orcamentoId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Link 3D desativado.", null, null));
    }

    @PostMapping("/orcamento/{orcamentoId}/renovar")
    public ResponseEntity<ApiResponse<Projeto3dLinkDTO>> renovar(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Novo link 3D criado.", service.renovar(orcamentoId, logadoId()), null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
