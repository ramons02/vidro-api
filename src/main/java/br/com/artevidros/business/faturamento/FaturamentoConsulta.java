package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Critério decidido (D1): conta o recebimento, pela data do lançamento realizado, mais as vendas externas. */
@Repository
public class FaturamentoConsulta implements IFaturamentoConsulta {
    private final JdbcTemplate jdbc;

    public FaturamentoConsulta(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public BigDecimal faturamento(LocalDate inicio, LocalDate fim) {
        return jdbc.queryForObject("SELECT (SELECT COALESCE(SUM(valor), 0) FROM lancamentos_financeiros WHERE ativo"
                + " AND tipo = 'RECEITA' AND situacao = 'REALIZADO' AND data_lancamento >= ? AND data_lancamento < ?)"
                + " + (SELECT COALESCE(SUM(valor), 0) FROM vendas_externas WHERE ativo AND data_venda >= ? AND data_venda < ?)",
                BigDecimal.class, inicio, fim, inicio, fim);
    }
}
