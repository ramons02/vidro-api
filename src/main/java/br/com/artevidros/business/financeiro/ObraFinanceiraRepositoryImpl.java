package br.com.artevidros.business.financeiro;

import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.clientes.TipoHistorico;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ObraFinanceiraRepositoryImpl implements IObraFinanceiraRepository {
    private static final String CONCLUIDA = "EXISTS (SELECT 1 FROM entregas_obra e WHERE e.orcamento_id = o.id AND e.ativo)";
    private static final String SELECT = "SELECT o.id, o.numero, c.nome AS cliente, c.nome_cif AS cliente_cif, o.descricao, o.descricao_cif, o.valor_total, " + CONCLUIDA
            + " AS concluida FROM orcamentos o JOIN clientes c ON c.id = o.cliente_id"
            + " WHERE o.status = 'APROVADO' AND o.ativo";

    private final RowMapper<ObraFinanceira> mapper = (rs, n) -> new ObraFinanceira(rs.getLong("id"),
            rs.getInt("numero"), this.cifrador.ler(rs.getString("cliente_cif"), rs.getString("cliente")),
            this.cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")),
            rs.getObject("valor_total", BigDecimal.class), rs.getBoolean("concluida"));

    private final JdbcTemplate jdbc;
    private br.com.artevidros.core.seguranca.CifradorCampo cifrador;

    public ObraFinanceiraRepositoryImpl(JdbcTemplate jdbc, br.com.artevidros.core.seguranca.CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public List<ObraFinanceira> listar() {
        return jdbc.query(SELECT + " ORDER BY o.numero DESC", mapper);
    }

    @Override
    public Optional<ObraFinanceira> buscarAprovada(long orcamentoId, boolean travar) {
        return jdbc.query(SELECT + " AND o.id = ?" + (travar ? " FOR UPDATE OF o" : ""), mapper, orcamentoId).stream()
                .findFirst();
    }

    @Override
    public boolean clientePossuiObra(long clienteId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM orcamentos o WHERE o.cliente_id = ?"
                + " AND o.status = 'APROVADO' AND o.ativo) OR EXISTS (SELECT 1 FROM lancamentos_financeiros l"
                + " JOIN orcamentos o ON o.id = l.orcamento_id WHERE o.cliente_id = ?)", Boolean.class, clienteId,
                clienteId));
    }

    @Override
    public List<HistoricoItemDTO> historicoDoCliente(long clienteId) {
        return jdbc.query("SELECT o.id, o.numero, o.descricao, o.descricao_cif, o.valor_total, " + CONCLUIDA + " AS concluida,"
                + " o.decidido_em FROM orcamentos o WHERE o.cliente_id = ? AND o.status = 'APROVADO' AND o.ativo"
                + " ORDER BY o.decidido_em DESC, o.id DESC",
                (rs, n) -> new HistoricoItemDTO(TipoHistorico.OBRA, rs.getLong("id"),
                        String.format("#%04d %s", rs.getInt("numero"),
                                cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao"))),
                        rs.getBoolean("concluida") ? "Concluída" : "Em andamento",
                        rs.getObject("valor_total", BigDecimal.class),
                        rs.getObject("decidido_em", OffsetDateTime.class)),
                clienteId);
    }
}
