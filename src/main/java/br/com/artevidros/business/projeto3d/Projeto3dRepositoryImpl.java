package br.com.artevidros.business.projeto3d;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class Projeto3dRepositoryImpl implements IProjeto3dRepository {

    private static final RowMapper<Projeto3dLinkModel> LINK = (rs, n) -> {
        Projeto3dLinkModel m = new Projeto3dLinkModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setToken(rs.getString("token"));
        m.setUsuarioId(rs.getLong("usuario_id"));
        m.setRevogadoEm(rs.getObject("revogado_em", OffsetDateTime.class));
        return m;
    };

    private final JdbcTemplate jdbc;

    public Projeto3dRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Projeto3dLinkModel> vigente(long orcamentoId) {
        return jdbc.query("SELECT * FROM projeto_3d_links WHERE orcamento_id = ? AND ativo", LINK, orcamentoId).stream()
                .findFirst();
    }

    @Override
    public boolean temHistorico(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM projeto_3d_links WHERE orcamento_id = ?)", Boolean.class, orcamentoId));
    }

    @Override
    public Projeto3dLinkModel inserir(long orcamentoId, String token, long usuarioId) {
        return jdbc.queryForObject("INSERT INTO projeto_3d_links (orcamento_id, token, usuario_id) VALUES (?, ?, ?) RETURNING *",
                LINK, orcamentoId, token, usuarioId);
    }

    @Override
    public int desativar(long orcamentoId) {
        return jdbc.update("UPDATE projeto_3d_links SET ativo = false, revogado_em = now() WHERE orcamento_id = ? AND ativo",
                orcamentoId);
    }

    @Override
    public Optional<Long> orcamentoDoTokenVigente(String token) {
        return jdbc.query("SELECT l.orcamento_id FROM projeto_3d_links l JOIN orcamentos o ON o.id = l.orcamento_id"
                + " WHERE l.token = ? AND l.ativo AND o.ativo", (rs, n) -> rs.getLong(1), token).stream().findFirst();
    }
}
