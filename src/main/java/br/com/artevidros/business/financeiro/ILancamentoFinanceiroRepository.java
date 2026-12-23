package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

public interface ILancamentoFinanceiroRepository extends IGenericRepository<LancamentoFinanceiroModel> {

    /** Somas do realizado no período. */
    record Totais(BigDecimal receitas, BigDecimal despesas) {}

    /** Receita e custo realizados de uma obra no período. */
    record LinhaObra(long orcamentoId, int numero, String cliente, String descricao, BigDecimal receita,
            BigDecimal custo) {}

    /** Valor da obra, recebido (receitas realizadas) e menor vencimento previsto. */
    record LinhaSaldo(long orcamentoId, int numero, String cliente, String descricao, BigDecimal valorObra,
            BigDecimal recebido, LocalDate proximoVencimento) {}

    Totais totais(LocalDate de, LocalDate ate);

    /** Receita realizada por mês de {@code de} até {@code ate}. */
    Map<YearMonth, BigDecimal> receitaPorMes(LocalDate de, LocalDate ate);

    /** Obras com movimento realizado no período. */
    List<LinhaObra> porObra(LocalDate de, LocalDate ate);

    /** Todas as obras Aprovadas com o recebido e o próximo vencimento; o saldo é calculado pelo serviço. */
    List<LinhaSaldo> saldos();

    BigDecimal receitaRealizadaDaObra(long orcamentoId);

    boolean existeReceitaAtiva(long orcamentoId);

    List<LancamentoFinanceiroModel> daObra(long orcamentoId);

    /** Soma de receita e de despesa realizadas de uma obra, sem filtro de período. */
    Totais totaisDaObra(long orcamentoId);
}
