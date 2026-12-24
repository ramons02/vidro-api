package br.com.artevidros.business.projeto3d;

import java.util.Optional;

public interface IProjeto3dRepository {

    /** Link vigente (ativo) do orçamento. */
    Optional<Projeto3dLinkModel> vigente(long orcamentoId);

    /** Se o orçamento já teve algum link, vigente ou desativado. */
    boolean temHistorico(long orcamentoId);

    Projeto3dLinkModel inserir(long orcamentoId, String token, long usuarioId);

    /** Desativa o vigente, se houver; devolve quantos links foram desativados. */
    int desativar(long orcamentoId);

    /** Id do orçamento ativo dono do link vigente com esse token; vazio nos demais casos. */
    Optional<Long> orcamentoDoTokenVigente(String token);
}
