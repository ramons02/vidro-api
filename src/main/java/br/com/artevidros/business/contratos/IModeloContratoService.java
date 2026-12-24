package br.com.artevidros.business.contratos;

public interface IModeloContratoService {

    ModeloContratoDTO vigente();

    /** Salva uma nova versão vigente; os contratos já gerados não mudam. */
    ModeloContratoDTO salvar(ModeloContratoRequest req, long usuarioId);
}
