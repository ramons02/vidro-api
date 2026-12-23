package br.com.artevidros.business.contratos;

import java.util.Optional;

public interface IModeloContratoRepository {

    Optional<ModeloContratoModel> buscarVigente();

    Optional<ModeloContratoModel> buscarPorId(long id);

    /**
     * Insere a próxima versão (máxima mais um, sem marca de exemplo) e inativa a anterior, na mesma transação.
     * Devolve a versão nova, já vigente.
     */
    ModeloContratoModel salvarNovaVersao(ModeloContratoModel novo);
}
