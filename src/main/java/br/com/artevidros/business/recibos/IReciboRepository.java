package br.com.artevidros.business.recibos;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.math.BigDecimal;
import java.util.List;

public interface IReciboRepository extends IGenericRepository<ReciboModel> {

    /** Trava até o fim da transação a gravação de recibos do orçamento ({@code pg_advisory_xact_lock}). */
    void travarOrcamento(long orcamentoId);

    /** Todos os recibos do orçamento, ativos e cancelados, pelo número. */
    List<ReciboModel> listarPorOrcamento(long orcamentoId);

    /** Soma dos valores dos recibos ativos. */
    BigDecimal somaAtivos(long orcamentoId);

    boolean existeAtivo(long orcamentoId);

    /** O número vem da sequência e nunca é reaproveitado. Devolve o id. */
    long inserir(ReciboModel novo);
}
