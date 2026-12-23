package br.com.artevidros.business.orcamentos;

public interface IDecisaoService {

    /** Marca o orçamento Enviado como Aprovado; repetir a decisão não altera nada. */
    OrcamentoResumoDTO aprovar(Long orcamentoId, Long usuarioId);

    /** Marca o orçamento Enviado e ainda não assinado como Recusado; repetir a decisão não altera nada. */
    OrcamentoResumoDTO recusar(Long orcamentoId, Long usuarioId);
}
