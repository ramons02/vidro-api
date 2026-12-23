package br.com.artevidros.business.guiaobra;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class EntregaObraRepositoryImpl implements IEntregaObraRepository {

    private static final String SELECT = "SELECT e.*, u.nome AS usuario_nome FROM entregas_obra e"
            + " JOIN usuarios u ON u.id = e.usuario_id";

    private static final RowMapper<EntregaObraModel> MAPPER = (rs, n) -> {
        EntregaObraModel e = new EntregaObraModel();
        e.setId(rs.getLong("id"));
        e.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        e.setAtivo(rs.getBoolean("ativo"));
        e.setOrcamentoId(rs.getLong("orcamento_id"));
        e.setAssinaturaPng(rs.getBytes("assinatura_png"));
        e.setAssinadoEm(rs.getObject("assinado_em", OffsetDateTime.class));
        e.setUsuarioId(rs.getLong("usuario_id"));
        e.setUsuarioNome(rs.getString("usuario_nome"));
        return e;
    };

    private final JdbcTemplate jdbc;

    public EntregaObraRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<EntregaObraModel> doOrcamento(long orcamentoId) {
        return jdbc.query(SELECT + " WHERE e.orcamento_id = ?", MAPPER, orcamentoId).stream().findFirst();
    }

    @Override
    public boolean existe(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM entregas_obra WHERE orcamento_id = ?)", Boolean.class, orcamentoId));
    }

    @Override
    public Optional<EntregaObraModel> inserir(long orcamentoId, byte[] assinaturaPng, long usuarioId) {
        int linhas = jdbc.update("INSERT INTO entregas_obra (orcamento_id, assinatura_png, usuario_id) VALUES (?, ?, ?)"
                + " ON CONFLICT (orcamento_id) DO NOTHING", orcamentoId, assinaturaPng, usuarioId);
        return linhas == 0 ? Optional.empty() : doOrcamento(orcamentoId);
    }
}
