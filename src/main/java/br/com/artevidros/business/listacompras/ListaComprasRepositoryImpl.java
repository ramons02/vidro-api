package br.com.artevidros.business.listacompras;

import br.com.artevidros.business.listacompras.CalculoListaCompras.MaterialCompra;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ListaComprasRepositoryImpl implements IListaComprasRepository {
    private static final String SELECT = "SELECT m.id, m.nome, m.unidade, m.preco, f.id AS fornecedor_id,"
            + " f.nome AS fornecedor_nome FROM materiais m LEFT JOIN fornecedores f ON f.id = m.fornecedor_id";

    private final JdbcTemplate jdbc;

    public ListaComprasRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<Long, MaterialCompra> materiais(Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, MaterialCompra> mapa = new HashMap<>();
        String marcas = String.join(",", Collections.nCopies(ids.size(), "?"));
        jdbc.query(SELECT + " WHERE m.id IN (" + marcas + ")", rs -> {
            MaterialCompra m = mapear(rs);
            mapa.put(m.id(), m);
        }, ids.toArray());
        return mapa;
    }

    @Override
    public List<MaterialCompra> perfisAtivos() {
        return jdbc.query(SELECT + " WHERE m.categoria = 'PERFIL' AND m.ativo ORDER BY m.nome_busca, m.id",
                (rs, n) -> mapear(rs));
    }

    private static MaterialCompra mapear(ResultSet rs) throws SQLException {
        return new MaterialCompra(rs.getLong("id"), rs.getString("nome"),
                CalculoListaCompras.rotuloUnidade(rs.getString("unidade")), rs.getBigDecimal("preco"),
                rs.getObject("fornecedor_id", Long.class), rs.getString("fornecedor_nome"));
    }
}
