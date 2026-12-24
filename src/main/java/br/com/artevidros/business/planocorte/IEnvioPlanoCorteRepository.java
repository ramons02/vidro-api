package br.com.artevidros.business.planocorte;

import java.util.List;

public interface IEnvioPlanoCorteRepository {

    /** Grava o envio e devolve o modelo com id e data. */
    EnvioPlanoCorteModel inserir(EnvioPlanoCorteModel envio);

    /** Envios do orçamento, do mais recente para o mais antigo. */
    List<EnvioPlanoCorteModel> doOrcamento(long orcamentoId);
}
