package br.com.artevidros.business.recibos;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ReciboRepositoryImpl extends AbstractRepository<ReciboModel> implements IReciboRepository {
    private static final RowMapper<ReciboModel> MAPPER = (rs, n) -> {
        ReciboModel r = new ReciboModel();
        r.setId(rs.getLong("id"));
        r.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        r.setAtivo(rs.getBoolean("ativo"));
        r.setNumero(rs.getInt("numero"));
        r.setOrcamentoId(rs.getLong("orcamento_id"));
        r.setNumeroOrcamento(rs.getString("numero_orcamento"));
        r.setClienteNome(rs.getString("cliente_nome"));
        r.setValor(rs.getBigDecimal("valor"));
        r.setReferencia(rs.getString("referencia"));
        r.setDataRecebimento(rs.getObject("data_recebimento", LocalDate.class));
        r.setUsuarioId(rs.getLong("usuario_id"));
        return r;
    };

    public ReciboRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "recibos";
    }

    @Override
    protected RowMapper<ReciboModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    public void travarOrcamento(long orcamentoId) {
        jdbc.query("SELECT pg_advisory_xact_lock(?)", rs -> {}, orcamentoId);
    }

    @Override
    public List<ReciboModel> listarPorOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM recibos WHERE orcamento_id = ? ORDER BY numero", MAPPER, orcamentoId);
    }

    @Override
    public BigDecimal somaAtivos(long orcamentoId) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(valor), 0) FROM recibos WHERE orcamento_id = ? AND ativo",
                BigDecimal.class, orcamentoId);
    }

    @Override
    public boolean existeAtivo(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM recibos WHERE orcamento_id = ? AND ativo)", Boolean.class, orcamentoId));
    }

    @Override
    public long inserir(ReciboModel r) {
        return jdbc.queryForObject("INSERT INTO recibos (orcamento_id, numero_orcamento, cliente_nome, valor,"
                + " referencia, data_recebimento, usuario_id) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id", Long.class,
                r.getOrcamentoId(), r.getNumeroOrcamento(), r.getClienteNome(), r.getValor(), r.getReferencia(),
                r.getDataRecebimento(), r.getUsuarioId());
    }

    @Override
    public ReciboModel salvar(ReciboModel model) {
        model.setId(inserir(model));
        return model;
    }

    @Override
    public void atualizar(ReciboModel model) {
        throw new UnsupportedOperationException("Recibos não são editados.");
    }
}
