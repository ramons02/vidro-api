package br.com.artevidros.business.contratos;

import br.com.artevidros.core.exceptions.HttpException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Modelo de contrato versionado (HU-27): uma versão vigente por vez. */
@Service
public class ModeloContratoService implements IModeloContratoService {
    private final IModeloContratoRepository repository;
    private final IModeloContratoValidation validation;

    public ModeloContratoService(IModeloContratoRepository repository, IModeloContratoValidation validation) {
        this.repository = repository;
        this.validation = validation;
    }

    @Override
    public ModeloContratoDTO vigente() {
        return ModeloContratoDTO.de(repository.buscarVigente()
                .orElseThrow(() -> new HttpException(HttpStatus.NOT_FOUND, "Modelo de contrato não encontrado.")));
    }

    @Override
    public ModeloContratoDTO salvar(ModeloContratoRequest req, long usuarioId) {
        validation.validar(req);
        ModeloContratoModel novo = new ModeloContratoModel();
        novo.setTitulo(req.titulo().trim());
        novo.setTexto(req.texto());
        novo.setEntradaPercentual(req.entradaPercentual());
        novo.setPrazoDiasUteis(req.prazoDiasUteis());
        novo.setGarantiaMeses(req.garantiaMeses());
        novo.setUsuarioId(usuarioId);
        return ModeloContratoDTO.de(repository.salvarNovaVersao(novo));
    }
}
