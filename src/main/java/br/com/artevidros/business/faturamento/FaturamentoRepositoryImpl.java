package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class FaturamentoRepositoryImpl implements IFaturamentoRepository {
    private final JdbcTemplate jdbc;
    private final RowMapper<VendaExternaDTO> mapper = (rs, n) -> new VendaExternaDTO(rs.getLong("id"),
            rs.getObject("data_venda", LocalDate.class), rs.getBigDecimal("valor"), rs.getString("descricao"));

    public FaturamentoRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<LimiteAplicavel> limiteAplicavel(int ano) {
        return jdbc.query("SELECT ano, valor FROM limites_mei WHERE ativo AND ano <= ? ORDER BY ano DESC LIMIT 1",
                (rs, n) -> new LimiteAplicavel(rs.getInt("ano"), rs.getBigDecimal("valor")), ano).stream().findFirst();
    }

    @Override
    public void salvarLimite(int ano, BigDecimal valor) {
        jdbc.update("INSERT INTO limites_mei (ano, valor) VALUES (?, ?) ON CONFLICT (ano) DO UPDATE SET valor = EXCLUDED.valor,"
                + " ativo = true", ano, valor);
    }

    @Override
    public long inserirVenda(LocalDate data, BigDecimal valor, String descricao, long usuarioId) {
        return jdbc.queryForObject("INSERT INTO vendas_externas (data_venda, valor, descricao, usuario_id) VALUES (?, ?, ?, ?)"
                + " RETURNING id", Long.class, data, valor, descricao, usuarioId);
    }

    @Override
    public boolean atualizarVenda(long id, LocalDate data, BigDecimal valor, String descricao) {
        return jdbc.update("UPDATE vendas_externas SET data_venda = ?, valor = ?, descricao = ? WHERE id = ? AND ativo",
                data, valor, descricao, id) > 0;
    }

    @Override
    public boolean excluirVenda(long id) {
        return jdbc.update("UPDATE vendas_externas SET ativo = false WHERE id = ? AND ativo", id) > 0;
    }

    @Override
    public Optional<VendaExternaDTO> buscarVenda(long id) {
        return jdbc.query("SELECT id, data_venda, valor, descricao FROM vendas_externas WHERE id = ? AND ativo", mapper, id)
                .stream().findFirst();
    }

    @Override
    public List<VendaExternaDTO> listarVendas(LocalDate inicio, LocalDate fim) {
        return jdbc.query("SELECT id, data_venda, valor, descricao FROM vendas_externas WHERE ativo AND data_venda >= ?"
                + " AND data_venda < ? ORDER BY data_venda DESC, id DESC", mapper, inicio, fim);
    }
}
