package br.com.artevidros.business.projetotempera;

import java.util.List;

public interface IEnvioTemperaRepository {

    /** Grava o envio e devolve o modelo com id e data. */
    EnvioTemperaModel inserir(EnvioTemperaModel envio);

    /** Envios do orçamento, do mais recente para o mais antigo. */
    List<EnvioTemperaModel> doOrcamento(long orcamentoId);

    boolean existeParaOrcamento(long orcamentoId);
}
