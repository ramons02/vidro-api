package br.com.artevidros.business.resumofiscal;

public interface IResumoFiscalService {

    /** PDF pronto, com o nome sugerido para o arquivo. */
    record Arquivo(byte[] pdf, String nome) {}

    /**
     * Gera o resumo de um orçamento Aprovado, sob demanda e sem gravar nada. Falha com 404 se não existir, 422 se não
     * estiver aprovado e 422 com a lista do que falta nos cadastros.
     */
    Arquivo gerar(Long orcamentoId);
}
