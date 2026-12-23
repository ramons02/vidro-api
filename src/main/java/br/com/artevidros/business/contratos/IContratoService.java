package br.com.artevidros.business.contratos;

public interface IContratoService {

    /** Arquivo gerado na hora, sem ser guardado. */
    record Arquivo(String nome, byte[] bytes) {}

    ContratoDTO gerar(ContratoRequest req, long usuarioId);

    ContratoDTO vigentePorOrcamento(long orcamentoId);

    Arquivo pdf(long id);
}
