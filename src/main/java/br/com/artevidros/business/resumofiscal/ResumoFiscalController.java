package br.com.artevidros.business.resumofiscal;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Resumo de execução para emissão fiscal (HU-29): só Administrador, sem link público e sem cache. */
@RestController
@RequestMapping("/api/orcamentos")
@PreAuthorize("hasRole('ADMIN')")
public class ResumoFiscalController {
    private final IResumoFiscalService service;

    public ResumoFiscalController(IResumoFiscalService service) {
        this.service = service;
    }

    @GetMapping("/{id}/resumo-fiscal")
    public ResponseEntity<byte[]> resumo(@PathVariable("id") Long id) {
        IResumoFiscalService.Arquivo a = service.gerar(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(a.nome()).build().toString())
                .cacheControl(CacheControl.noStore()).body(a.pdf());
    }
}
