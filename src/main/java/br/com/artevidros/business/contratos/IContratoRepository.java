package br.com.artevidros.business.contratos;

import java.util.Optional;

public interface IContratoRepository {

    Optional<ContratoModel> buscarPorId(long id);

    Optional<ContratoModel> buscarVigentePorOrcamento(long orcamentoId);

    /** Trava até o fim da transação a geração de documentos do orçamento. */
    void travarOrcamento(long orcamentoId);

    /** Inativa o contrato vigente do orçamento, se houver, e grava o novo como vigente. Devolve o id. */
    long substituirVigente(ContratoModel novo);
}
