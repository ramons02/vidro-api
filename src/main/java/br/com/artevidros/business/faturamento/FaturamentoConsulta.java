package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Critério D1: valor do orçamento aprovado pela data de conclusão, mais as vendas externas pela data da venda. */
@Repository
public class FaturamentoConsulta implements IFaturamentoConsulta {
    private final JdbcTemplate jdbc;

    public FaturamentoConsulta(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public BigDecimal faturamento(LocalDate inicio, LocalDate fim) {
        return jdbc.queryForObject("SELECT (SELECT COALESCE(SUM(valor_total), 0) FROM orcamentos WHERE ativo AND status = 'APROVADO'"
                + " AND data_conclusao >= ? AND data_conclusao < ?)"
                + " + (SELECT COALESCE(SUM(valor), 0) FROM vendas_externas WHERE ativo AND data_venda >= ? AND data_venda < ?)",
                BigDecimal.class, inicio, fim, inicio, fim);
    }

    @Override
    public SemData semDataConclusao() {
        return jdbc.queryForObject("SELECT COUNT(*), COALESCE(SUM(valor_total), 0) FROM orcamentos WHERE ativo"
                + " AND status = 'APROVADO' AND data_conclusao IS NULL",
                (rs, n) -> new SemData(rs.getInt(1), rs.getBigDecimal(2)));
    }
}
