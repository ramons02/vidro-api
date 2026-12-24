package br.com.artevidros.business.contratos;

public interface IModeloContratoValidation {

    /** Recusa título, texto, campos e faixas inválidos com a mensagem do campo (400). */
    void validar(ModeloContratoRequest req);
}
