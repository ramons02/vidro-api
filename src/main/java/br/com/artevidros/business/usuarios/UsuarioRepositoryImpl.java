package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepositoryImpl extends AbstractRepository<UsuarioModel> implements IUsuarioRepository {

    private static final RowMapper<UsuarioModel> MAPPER = (rs, n) -> {
        UsuarioModel u = new UsuarioModel();
        u.setId(rs.getLong("id"));
        u.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        u.setAtivo(rs.getBoolean("ativo"));
        u.setNome(rs.getString("nome"));
        u.setEmail(rs.getString("email"));
        u.setSenhaHash(rs.getString("senha_hash"));
        u.setSenhaProvisoria(rs.getBoolean("senha_provisoria"));
        u.setPerfil(PerfilUsuario.valueOf(rs.getString("perfil")));
        u.setTentativasFalhas(rs.getInt("tentativas_falhas"));
        u.setBloqueadoAte(rs.getObject("bloqueado_ate", OffsetDateTime.class));
        u.setSenhaProvisoriaExpiraEm(rs.getObject("senha_provisoria_expira_em", OffsetDateTime.class));
        return u;
    };

    public UsuarioRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "usuarios";
    }

    @Override
    protected RowMapper<UsuarioModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    public UsuarioModel salvar(UsuarioModel u) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO usuarios (nome, email, senha_hash, senha_provisoria, senha_provisoria_expira_em, perfil, ativo)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, u.getNome());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getSenhaHash());
            ps.setBoolean(4, u.isSenhaProvisoria());
            ps.setObject(5, u.getSenhaProvisoriaExpiraEm());
            ps.setString(6, u.getPerfil().name());
            ps.setBoolean(7, u.isAtivo());
            return ps;
        }, chave);
        u.setId(((Number) chave.getKeys().get("id")).longValue());
        return u;
    }

    @Override
    public void atualizar(UsuarioModel u) {
        jdbc.update("UPDATE usuarios SET nome = ?, email = ?, senha_hash = ?, senha_provisoria = ?, ativo = ? WHERE id = ?",
                u.getNome(), u.getEmail(), u.getSenhaHash(), u.isSenhaProvisoria(), u.isAtivo(), u.getId());
    }

    @Override
    public void definirSenha(Long id, String senhaHash, boolean provisoria, OffsetDateTime expiraEm) {
        jdbc.update("UPDATE usuarios SET senha_hash = ?, senha_provisoria = ?, senha_provisoria_expira_em = ?,"
                + " tentativas_falhas = 0, bloqueado_ate = NULL WHERE id = ?", senhaHash, provisoria, expiraEm, id);
    }

    @Override
    public List<UsuarioModel> listarParaGestao(Long logadoId) {
        return jdbc.query(getSelectSql() + " ORDER BY (id = ?) DESC, data_hora_criacao, id", MAPPER, logadoId);
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE usuarios SET ativo = ? WHERE id = ?", ativo, id);
    }

    @Override
    public Optional<UsuarioModel> buscarPorEmail(String email) {
        return jdbc.query(getSelectSql() + " WHERE email = ?", MAPPER, email).stream().findFirst();
    }

    @Override
    public int somarFalha(Long id) {
        Integer total = jdbc.queryForObject(
                "UPDATE usuarios SET tentativas_falhas = tentativas_falhas + 1 WHERE id = ? RETURNING tentativas_falhas",
                Integer.class, id);
        return total == null ? 0 : total;
    }

    @Override
    public void bloquearAte(Long id, OffsetDateTime ate) {
        jdbc.update("UPDATE usuarios SET bloqueado_ate = ?, tentativas_falhas = 0 WHERE id = ?", ate, id);
    }

    @Override
    public void zerarFalhas(Long id) {
        jdbc.update("UPDATE usuarios SET tentativas_falhas = 0, bloqueado_ate = NULL WHERE id = ?", id);
    }
}
