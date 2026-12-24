package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.dto.ListaComprasDTO;
import br.com.artevidros.core.controllers.response.ApiResponse;
import br.com.artevidros.core.exceptions.HttpException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Lista de compras (HU-26). Toda a regra fica no serviço. */
@RestController
@RequestMapping("/api/lista-compras")
@PreAuthorize("hasRole('ADMIN')")
public class ListaComprasController {
    private static final MediaType XLSX = MediaType
            .parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final IListaComprasService service;

    public ListaComprasController(IListaComprasService service) {
        this.service = service;
    }

    @GetMapping("/orcamento/{orcamentoId}")
    public ResponseEntity<ApiResponse<ListaComprasDTO>> lista(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestParam(value = "abaterEstoque", defaultValue = "true") String abaterEstoque) {
        ListaComprasDTO lista = service.gerar(orcamentoId, booleano(abaterEstoque));
        return ResponseEntity.ok(new ApiResponse<>(true, "Lista de compras gerada.", lista, null));
    }

    @GetMapping("/orcamento/{orcamentoId}/excel")
    public ResponseEntity<byte[]> excel(@PathVariable("orcamentoId") Long orcamentoId,
            @RequestParam(value = "abaterEstoque", defaultValue = "true") String abaterEstoque) {
        IListaComprasService.Arquivo a = service.excel(orcamentoId, booleano(abaterEstoque));
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + a.nome() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store").body(a.bytes());
    }

    private static boolean booleano(String valor) {
        if ("true".equalsIgnoreCase(valor)) {
            return true;
        }
        if ("false".equalsIgnoreCase(valor)) {
            return false;
        }
        throw new HttpException(HttpStatus.BAD_REQUEST, "Parâmetro inválido.");
    }
}
