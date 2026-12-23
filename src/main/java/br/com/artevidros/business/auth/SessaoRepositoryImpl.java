package br.com.artevidros.business.auth;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class SessaoRepositoryImpl extends AbstractRepository<SessaoModel> implements ISessaoRepository {

    private static final RowMapper<SessaoModel> MAPPER = (rs, n) -> {
        SessaoModel s = new SessaoModel();
        s.setId(rs.getLong("id"));
        s.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        s.setAtivo(rs.getBoolean("ativo"));
        s.setUsuarioId(rs.getLong("usuario_id"));
        s.setTokenHash(rs.getString("token_hash"));
        s.setManterConectado(rs.getBoolean("manter_conectado"));
        s.setExpiraEm(rs.getObject("expira_em", OffsetDateTime.class));
        s.setRevogadaEm(rs.getObject("revogada_em", OffsetDateTime.class));
        return s;
    };

    public SessaoRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "sessoes";
    }

    @Override
    protected RowMapper<SessaoModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    public SessaoModel salvar(SessaoModel s) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO sessoes (usuario_id, token_hash, manter_conectado, expira_em) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, s.getUsuarioId());
            ps.setString(2, s.getTokenHash());
            ps.setBoolean(3, s.isManterConectado());
            ps.setObject(4, s.getExpiraEm());
            return ps;
        }, chave);
        s.setId(((Number) chave.getKeys().get("id")).longValue());
        return s;
    }

    @Override
    public void atualizar(SessaoModel s) {
        jdbc.update("UPDATE sessoes SET expira_em = ?, revogada_em = ? WHERE id = ?",
                s.getExpiraEm(), s.getRevogadaEm(), s.getId());
    }

    @Override
    public Optional<SessaoModel> buscarPorHash(String tokenHash) {
        return jdbc.query(getSelectSql() + " WHERE token_hash = ?", MAPPER, tokenHash).stream().findFirst();
    }

    @Override
    public void revogar(Long id, OffsetDateTime quando) {
        jdbc.update("UPDATE sessoes SET revogada_em = ? WHERE id = ? AND revogada_em IS NULL", quando, id);
    }

    @Override
    public void revogarTodasDoUsuario(Long usuarioId, OffsetDateTime quando) {
        jdbc.update("UPDATE sessoes SET revogada_em = ? WHERE usuario_id = ? AND revogada_em IS NULL",
                quando, usuarioId);
    }
}
