package br.com.artevidros.business.orcamentos;

import java.util.List;

/**
 * Criação e salvamento do rascunho. Medidas, percentual, validade e quantidade chegam como texto para a API explicar o
 * erro; valores calculados enviados pelo cliente são ignorados. A {@code versao} só vale no salvamento.
 */
public record OrcamentoRequest(String idLocal, Long clienteId, String descricao, String percentualInstalacao,
        String validadeDias, Integer versao, List<ItemRequest> itens, String desconto, String formaPagamento,
        Boolean solicitarNf) {

    /** Sem a marcação de nota (HU-29): nulo vale a regra automática de marcação ao definir ou trocar o cliente. */
    public OrcamentoRequest(String idLocal, Long clienteId, String descricao, String percentualInstalacao,
            String validadeDias, Integer versao, List<ItemRequest> itens, String desconto, String formaPagamento) {
        this(idLocal, clienteId, descricao, percentualInstalacao, validadeDias, versao, itens, desconto, formaPagamento,
                null);
    }

    /**
     * Sem desconto nem forma de pagamento. Nesses dois campos (HU-30), nulo mantém o valor gravado (no cadastro, zero e
     * nenhuma forma) e texto vazio na forma de pagamento a apaga.
     */
    public OrcamentoRequest(String idLocal, Long clienteId, String descricao, String percentualInstalacao,
            String validadeDias, Integer versao, List<ItemRequest> itens) {
        this(idLocal, clienteId, descricao, percentualInstalacao, validadeDias, versao, itens, null, null, null);
    }

    /**
     * Item de vidro ou de esquadria. O {@code id} identifica um item já gravado; sem ele, o item é novo. Sem {@code tipo}
     * vale VIDRO. O bloco {@code esquadria} só vale para o tipo ESQUADRIA; produto, modelo, folhas e cor (HU-36), só para
     * VIDRO, e ausentes mantêm o que o item já tem.
     */
    public record ItemRequest(Long id, String idLocal, String tipo, Long materialId, String larguraCm, String alturaCm,
            String quantidade, EsquadriaRequest esquadria, String produto, String modeloPeca, String folhas,
            String corFerragem) {}

    /** Escolhas da esquadria; trespasse, desconto, preço e cortes vêm sempre do cadastro. */
    public record EsquadriaRequest(Long tipologiaId, Long linhaId, Long corId) {}
}
