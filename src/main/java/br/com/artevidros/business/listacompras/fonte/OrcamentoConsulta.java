package br.com.artevidros.business.listacompras.fonte;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import java.util.Optional;

/** Número e situação do orçamento (HU-15). */
public interface OrcamentoConsulta {

    record Resumo(long id, int numero, StatusOrcamento status) {}

    Optional<Resumo> buscar(long orcamentoId);
}
