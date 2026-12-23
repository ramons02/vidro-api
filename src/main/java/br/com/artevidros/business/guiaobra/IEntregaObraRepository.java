package br.com.artevidros.business.guiaobra;

import java.util.Optional;

public interface IEntregaObraRepository {

    /** Entrega do orçamento, com o nome do usuário; a imagem vem junto. */
    Optional<EntregaObraModel> doOrcamento(long orcamentoId);

    boolean existe(long orcamentoId);

    /** Grava a entrega; vazio se o orçamento já tinha uma. */
    Optional<EntregaObraModel> inserir(long orcamentoId, byte[] assinaturaPng, long usuarioId);
}
