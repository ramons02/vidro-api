package br.com.artevidros.business.orcamentos;

import java.util.List;
import java.util.Optional;

public interface IOrcamentoListagemRepository {

    /**
     * Página da lista por número decrescente. {@code termoNome} já vem normalizado (minúsculas, sem acento) e
     * {@code numero} é o número procurado; ambos nulos significam sem busca. Os dois, quando presentes, formam um OU.
     */
    List<OrcamentoResumoModel> listar(StatusOrcamento status, String termoNome, Integer numero, int tamanho,
            int deslocamento);

    long contar(StatusOrcamento status, String termoNome, Integer numero);

    Optional<OrcamentoResumoModel> buscarResumo(long id);
}
