package br.com.artevidros.business.recibos;

import br.com.artevidros.core.services.IGenericService;

public interface IReciboService extends IGenericService<ReciboDTO> {

    /** Arquivo gerado na hora, sem ser guardado. */
    record Arquivo(String nome, byte[] bytes) {}

    ReciboDTO gerar(ReciboRequest req, long usuarioId);

    ResumoRecibosDTO resumo(long orcamentoId);

    Arquivo pdf(long id);
}
