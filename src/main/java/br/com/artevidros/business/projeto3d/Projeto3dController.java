package br.com.artevidros.business.projeto3d;

import br.com.artevidros.business.projeto3d.dto.EstadoProjeto3dDTO;
import br.com.artevidros.business.projeto3d.dto.FotoAmbienteDTO;
import br.com.artevidros.business.projeto3d.dto.PosicaoRequest;
import br.com.artevidros.business.projeto3d.dto.Projeto3dLinkDTO;
import br.com.artevidros.core.controllers.response.ApiResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import java.io.IOException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Área administrativa do projeto 3D (HU-28): estado, link, QR Code, desativar e renovar. */
@RestController
@RequestMapping("/api/orcamentos/{orcamentoId}/projeto-3d")
@PreAuthorize("hasRole('ADMIN')")
public class Projeto3dController {
    private final IProjeto3dService service;

    public Projeto3dController(IProjeto3dService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<EstadoProjeto3dDTO>> estado(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.ok(new ApiResponse<>(true, "OK", service.estado(orcamentoId), null));
    }

    @PostMapping("/link")
    public ResponseEntity<ApiResponse<Projeto3dLinkDTO>> link(@PathVariable("orcamentoId") Long orcamentoId) {
        IProjeto3dService.ResultadoLink r = service.obterOuCriar(orcamentoId, logadoId());
        return ResponseEntity.status(r.criado() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(new ApiResponse<>(true, r.criado() ? "Link 3D criado." : "Link 3D disponível.", r.link(), null));
    }

    @GetMapping("/qrcode")
    public ResponseEntity<byte[]> qrCode(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestParam(name = "tamanho", required = false) Integer tamanho) {
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(service.qrCodePng(orcamentoId, tamanho, logadoId()));
    }

    @PostMapping("/desativar")
    public ResponseEntity<ApiResponse<Void>> desativar(@PathVariable("orcamentoId") Long orcamentoId) {
        service.desativar(orcamentoId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Link 3D desativado.", null, null));
    }

    @PostMapping("/renovar")
    public ResponseEntity<ApiResponse<Projeto3dLinkDTO>> renovar(@PathVariable("orcamentoId") Long orcamentoId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(true, "Novo link 3D criado.", service.renovar(orcamentoId, logadoId()), null));
    }

    @PutMapping("/foto")
    public ResponseEntity<ApiResponse<FotoAmbienteDTO>> salvarFoto(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestParam("arquivo") MultipartFile arquivo) throws IOException {
        return ResponseEntity.ok(new ApiResponse<>(true, "Foto salva.", service.salvarFoto(orcamentoId, arquivo.getBytes()), null));
    }

    @GetMapping("/foto")
    public ResponseEntity<byte[]> foto(@PathVariable("orcamentoId") Long orcamentoId) {
        FotoArquivo f = service.foto(orcamentoId);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.tipo())).header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(f.bytes());
    }

    @DeleteMapping("/foto")
    public ResponseEntity<ApiResponse<Void>> excluirFoto(@PathVariable("orcamentoId") Long orcamentoId) {
        service.excluirFoto(orcamentoId);
        return ResponseEntity.ok(new ApiResponse<>(true, "Foto excluída.", null, null));
    }

    @PutMapping("/posicao")
    public ResponseEntity<ApiResponse<Void>> posicao(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestBody(required = false) PosicaoRequest req) {
        service.salvarPosicao(orcamentoId, req);
        return ResponseEntity.ok(new ApiResponse<>(true, "Posição salva.", null, null));
    }

    private static Long logadoId() {
        return Long.valueOf(SecurityContextHolder.getContext().getAuthentication().getName());
    }
}
