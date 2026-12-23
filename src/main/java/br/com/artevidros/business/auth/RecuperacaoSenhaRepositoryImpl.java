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
public class RecuperacaoSenhaRepositoryImpl extends AbstractRepository<RecuperacaoSenhaModel>
        implements IRecuperacaoSenhaRepository {

    private static final RowMapper<RecuperacaoSenhaModel> MAPPER = (rs, n) -> {
        RecuperacaoSenhaModel r = new RecuperacaoSenhaModel();
        r.setId(rs.getLong("id"));
        r.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        r.setAtivo(rs.getBoolean("ativo"));
        r.setUsuarioId(rs.getLong("usuario_id"));
        r.setTokenHash(rs.getString("token_hash"));
        r.setExpiraEm(rs.getObject("expira_em", OffsetDateTime.class));
        r.setUsadoEm(rs.getObject("usado_em", OffsetDateTime.class));
        return r;
    };

    public RecuperacaoSenhaRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "recuperacoes_senha";
    }

    @Override
    protected RowMapper<RecuperacaoSenhaModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    public RecuperacaoSenhaModel salvar(RecuperacaoSenhaModel r) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO recuperacoes_senha (usuario_id, token_hash, expira_em) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, r.getUsuarioId());
            ps.setString(2, r.getTokenHash());
            ps.setObject(3, r.getExpiraEm());
            return ps;
        }, chave);
        r.setId(((Number) chave.getKeys().get("id")).longValue());
        return r;
    }

    @Override
    public void atualizar(RecuperacaoSenhaModel r) {
        jdbc.update("UPDATE recuperacoes_senha SET ativo = ?, usado_em = ? WHERE id = ?", r.isAtivo(), r.getUsadoEm(),
                r.getId());
    }

    @Override
    public void invalidarPendentes(Long usuarioId) {
        jdbc.update("UPDATE recuperacoes_senha SET ativo = false WHERE usuario_id = ? AND usado_em IS NULL", usuarioId);
    }

    @Override
    public int contarNaUltimaHora(Long usuarioId) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM recuperacoes_senha WHERE usuario_id = ?"
                + " AND data_hora_criacao > now() - interval '1 hour'", Integer.class, usuarioId);
        return total == null ? 0 : total;
    }

    @Override
    public Optional<RecuperacaoSenhaModel> buscarValidoPorHash(String tokenHash, OffsetDateTime agora) {
        return jdbc.query(getSelectSql() + " WHERE token_hash = ? AND ativo = true AND usado_em IS NULL"
                + " AND expira_em > ?", MAPPER, tokenHash, agora).stream().findFirst();
    }

    @Override
    public void marcarUsado(Long id, OffsetDateTime quando) {
        jdbc.update("UPDATE recuperacoes_senha SET usado_em = ? WHERE id = ?", quando, id);
    }
}
