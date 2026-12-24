package br.com.artevidros.business.projeto3d;

import java.math.BigDecimal;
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

    /** Foto do local e posição do orçamento, com o estado do item posicionado. */
    Optional<Projeto3dAmbienteModel> ambiente(long orcamentoId);

    /** Grava ou troca a foto do orçamento e apaga a posição. */
    void gravarAmbiente(long orcamentoId, String caminho, int larguraPx, int alturaPx);

    void excluirAmbiente(long orcamentoId);

    void salvarPosicao(long orcamentoId, long itemId, BigDecimal x, BigDecimal y, BigDecimal largura, BigDecimal rotacao,
            BigDecimal giro);

    /** Se o item existe, está ativo e pertence ao orçamento. */
    boolean itemAtivoDoOrcamento(long orcamentoId, long itemId);
}
