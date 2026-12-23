package br.com.artevidros.business.guiaobra;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface IGuiaEtapaRepository {

    /** Etapas do orçamento, instalador primeiro, na ordem do modelo. */
    List<GuiaEtapaModel> doOrcamento(long orcamentoId);

    /** Cria as etapas da lista que ainda não existem; em corrida a linha repetida é ignorada. */
    void criarSeAusentes(long orcamentoId, ListaGuia lista, List<String> descricoes);

    Optional<GuiaEtapaModel> buscar(long orcamentoId, long etapaId);

    /** Grava a conclusão; {@code concluidaEm} é nulo quando a etapa volta a pendente. */
    void atualizarConclusao(long etapaId, boolean concluida, OffsetDateTime concluidaEm);
}
