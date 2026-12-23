package br.com.artevidros.business.propostas.assinatura;

import java.util.Optional;

public interface IAssinaturaRepository {

    Optional<AssinaturaModel> doOrcamento(long orcamentoId);

    boolean existePara(long orcamentoId);

    void inserir(AssinaturaModel assinatura);
}
