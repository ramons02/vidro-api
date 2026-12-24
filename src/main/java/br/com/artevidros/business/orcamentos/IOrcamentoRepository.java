package br.com.artevidros.business.orcamentos;

import br.com.artevidros.business.clientes.HistoricoItemDTO;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IOrcamentoRepository {

    Optional<OrcamentoModel> buscarPorId(long id);

    /** Lê e trava a linha até o fim da transação, para serializar salvamentos concorrentes. */
    Optional<OrcamentoModel> buscarPorIdTravando(long id);

    Optional<OrcamentoModel> buscarPorIdLocal(UUID idLocal);

    /** Itens ativos, na ordem de posição. */
    List<OrcamentoItemModel> itensAtivos(long orcamentoId);

    /**
     * Grava o orçamento novo (o número vem da sequência). Devolve o id, ou vazio se o {@code idLocal} já existia
     * (reenvio simultâneo).
     */
    Optional<Long> inserir(OrcamentoModel o);

    /** Atualiza os campos editáveis e os totais, soma 1 à versão e renova {@code atualizado_em}. */
    void atualizar(OrcamentoModel o);

    /** Grava ou apaga (nulo) a data de conclusão da obra; não mexe em valores nem na versão (HU-30). */
    void definirDataConclusao(long id, java.time.LocalDate data);

    /** Grava a marcação de nota fiscal sem mexer em valores nem na versão (HU-29). */
    void definirSolicitarNf(long id, boolean solicitar);

    /** Grava o horário da última edição aceita, sem mexer na versão (sincronização, HU-22). */
    void definirEditadoEm(long id, java.time.OffsetDateTime editadoEm);

    /** Rascunhos ativos alterados depois de {@code desde} (nulo lista todos), do mais antigo ao mais novo. */
    List<OrcamentoModel> rascunhosDesde(java.time.OffsetDateTime desde);

    /** Ids dos orçamentos que deixaram de ser rascunho (ou foram inativados) depois de {@code desde}. */
    List<Long> idsForaDeRascunhoDesde(java.time.OffsetDateTime desde);

    long inserirItem(OrcamentoItemModel i);

    void atualizarItem(OrcamentoItemModel i);

    void inativarItem(long itemId);

    /** Passa o orçamento a Enviado, com a data do envio e a data limite da validade (HU-13). */
    void marcarEnviado(long id, java.time.OffsetDateTime enviadoEm, java.time.LocalDate validoAte);

    /** Grava a decisão (Aprovado ou Recusado) de um orçamento Enviado, com data, hora e usuário (HU-15). */
    void registrarDecisao(long id, StatusOrcamento status, long usuarioId);

    /** Grava {@code congelado_em} se ainda estiver vazio. */
    void congelar(long id);

    boolean existePorCliente(long clienteId);

    boolean existePorMaterial(long materialId);

    List<HistoricoItemDTO> historicoDoCliente(long clienteId);
}
