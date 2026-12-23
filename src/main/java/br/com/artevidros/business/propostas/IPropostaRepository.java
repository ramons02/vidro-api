package br.com.artevidros.business.propostas;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface IPropostaRepository {

    /** PDF de maior versão do orçamento. */
    Optional<PropostaPdfModel> ultimoPdf(long orcamentoId);

    /** PDF de maior versão sem assinatura (o documento que o cliente assina). */
    Optional<PropostaPdfModel> ultimoPdfSemAssinatura(long orcamentoId);

    void inserirPdf(PropostaPdfModel pdf);

    /** Atualiza tamanho, hash e data depois de regenerar o arquivo. */
    void atualizarPdf(long id, long tamanhoBytes, String hashSha256);

    Optional<PropostaLinkModel> linkDoOrcamento(long orcamentoId);

    void inserirLink(long orcamentoId, String token, OffsetDateTime expiraEm);

    /** Link ainda válido (não revogado nem expirado) pelo token; vazio nos demais casos. */
    Optional<PropostaLinkModel> linkValido(String token);
}
