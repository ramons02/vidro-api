package br.com.artevidros.business.guiaobra;

public interface IGuiaObraService {

    /** Devolve a guia do orçamento Aprovado, criando as etapas na primeira chamada. */
    GuiaObraDTO guia(Long orcamentoId);

    GuiaObraDTO.EtapaAtualizada marcarEtapa(Long orcamentoId, Long etapaId, EtapaRequest req);

    GuiaObraDTO.Entrega registrarEntrega(Long orcamentoId, EntregaRequest req, Long usuarioId);

    /** Bytes do PNG da assinatura registrada. */
    byte[] assinatura(Long orcamentoId);
}
