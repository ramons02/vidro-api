package br.com.artevidros.business.orcamentos;

public interface IOrcamentoService {

    /** Resultado da criação: {@code criado} é falso quando o {@code idLocal} já existia (reenvio da fila). */
    record ResultadoCriacao(OrcamentoDTO orcamento, boolean criado) {}

    ResultadoCriacao criar(OrcamentoRequest req);

    OrcamentoDTO buscarPorId(Long id);

    /** Salva o rascunho: confere a versão, recalcula tudo com os preços vigentes e soma 1 à versão. */
    OrcamentoDTO salvar(Long id, OrcamentoRequest req);

    /**
     * Grava ou apaga (texto vazio ou nulo) a data de conclusão da obra de um orçamento Aprovado (HU-30). A data fica entre
     * a aprovação e hoje e não altera valores.
     */
    OrcamentoDTO definirConclusao(Long id, String dataConclusao);

    /**
     * Marca ou desmarca o pedido de nota fiscal (HU-29) em qualquer situação menos Recusado, sem alterar valores.
     * Cliente com CNPJ não pode ser desmarcado.
     */
    OrcamentoDTO definirSolicitarNf(Long id, Boolean solicitar);

    /** Rascunho com o horário da última edição aceita, como a base de sincronização o leva ao aparelho. */
    record RascunhoSincronizado(OrcamentoDTO orcamento, java.time.OffsetDateTime editadoEm) {}

    /** Estado do orçamento que a sincronização compara antes de aplicar uma edição (HU-22). */
    record EstadoSincronizacao(Long id, int versao, StatusOrcamento status, boolean congelado,
            java.time.OffsetDateTime editadoEm, String idLocal) {}

    /** Localiza por id ou, se este for nulo, por {@code idLocal}, travando a linha até o fim da transação. */
    java.util.Optional<EstadoSincronizacao> travarParaSincronizacao(Long id, java.util.UUID idLocal);

    /** Rascunhos alterados depois de {@code desde} (nulo lista todos), sem alterar nada (HU-22). */
    java.util.List<RascunhoSincronizado> rascunhosDesde(java.time.OffsetDateTime desde);

    /** Ids dos orçamentos que deixaram de ser rascunho depois de {@code desde} (HU-22). */
    java.util.List<Long> idsForaDeRascunhoDesde(java.time.OffsetDateTime desde);

    /** Grava o horário da edição aceita vinda de um aparelho, sem alterar a versão (HU-22). */
    void registrarEdicao(Long id, java.time.OffsetDateTime editadoEm);

    /** Congela o orçamento (envio, HU-13): a partir daqui nenhuma gravação nem preço o altera. */
    void congelar(Long id);
}
