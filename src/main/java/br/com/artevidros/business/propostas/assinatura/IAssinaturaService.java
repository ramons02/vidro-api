package br.com.artevidros.business.propostas.assinatura;

public interface IAssinaturaService {

    /** Registra a assinatura do cliente e gera a versão assinada do PDF, numa transação. */
    AssinaturaDTO assinar(Long orcamentoId, AssinaturaRequest req, String ip, String aparelho);

    /** A assinatura do orçamento; 404 quando ainda não assinada. */
    AssinaturaDTO consultar(Long orcamentoId);

    /** Verdadeiro quando o orçamento já foi assinado (a HU-15 usa para bloquear Recusado). */
    boolean existePara(long orcamentoId);
}
