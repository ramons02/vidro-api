package br.com.artevidros.business.orcamentos;

import java.util.List;

/**
 * Criação e salvamento do rascunho. Medidas, percentual, validade e quantidade chegam como texto para a API explicar o
 * erro; valores calculados enviados pelo cliente são ignorados. A {@code versao} só vale no salvamento.
 */
public record OrcamentoRequest(String idLocal, Long clienteId, String descricao, String percentualInstalacao,
        String validadeDias, Integer versao, List<ItemRequest> itens) {

    /** Item de vidro. O {@code id} identifica um item já gravado; sem ele, o item é novo. */
    public record ItemRequest(Long id, String idLocal, String tipo, Long materialId, String larguraCm, String alturaCm,
            String quantidade) {}
}
