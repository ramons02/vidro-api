package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.controllers.GenericController;
import br.com.artevidros.core.services.IGenericService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Biblioteca de tipologias (HU-08): somente leitura, herdada do controlador genérico. */
@RestController
@RequestMapping("/api/tipologias")
@PreAuthorize("hasRole('ADMIN')")
public class TipologiaController extends GenericController<TipologiaDTO> {
    private final ITipologiaService service;

    public TipologiaController(ITipologiaService service) {
        this.service = service;
    }

    @Override
    protected IGenericService<TipologiaDTO> getService() {
        return service;
    }
}
