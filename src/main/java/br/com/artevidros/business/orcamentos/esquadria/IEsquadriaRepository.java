package br.com.artevidros.business.orcamentos.esquadria;

import java.util.Optional;

public interface IEsquadriaRepository {

    /** Esquadria ativa do item, com os cortes ativos em ordem. */
    Optional<ItemEsquadriaModel> buscarPorItem(long itemId);

    /**
     * Grava a esquadria do item (atualiza o registro único do item ou o cria), deixa inativos os cortes anteriores e
     * grava os novos.
     */
    void substituir(long itemId, ItemEsquadriaModel esquadria);

    /** Deixa inativos a esquadria e os cortes do item (item removido ou que voltou a ser vidro). */
    void descartar(long itemId);
}
