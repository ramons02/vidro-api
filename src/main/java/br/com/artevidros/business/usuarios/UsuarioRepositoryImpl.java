package br.com.artevidros.business.usuarios;

import br.com.artevidros.core.repositories.AbstractRepository;
import br.com.artevidros.core.seguranca.CifradorCampo;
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

    static final String CONTEXTO_EMAIL = "usuario.email";

    private final CifradorCampo cifrador;
    private final RowMapper<UsuarioModel> mapper = this::mapear;

    private UsuarioModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        UsuarioModel u = new UsuarioModel();
        u.setId(rs.getLong("id"));
        u.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        u.setAtivo(rs.getBoolean("ativo"));
        u.setNome(rs.getString("nome"));
        u.setEmail(cifrador.ler(rs.getString("email_cif"), rs.getString("email")));
        u.setSenhaHash(rs.getString("senha_hash"));
        u.setSenhaProvisoria(rs.getBoolean("senha_provisoria"));
        u.setPerfil(PerfilUsuario.valueOf(rs.getString("perfil")));
        u.setTentativasFalhas(rs.getInt("tentativas_falhas"));
        u.setBloqueadoAte(rs.getObject("bloqueado_ate", OffsetDateTime.class));
        u.setSenhaProvisoriaExpiraEm(rs.getObject("senha_provisoria_expira_em", OffsetDateTime.class));
        return u;
    }

    public UsuarioRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        super(jdbc);
        this.cifrador = cifrador;
    }

    @Override
    protected String getTableName() {
        return "usuarios";
    }

    @Override
    protected RowMapper<UsuarioModel> getRowMapper() {
        return mapper;
    }

    @Override
    public UsuarioModel salvar(UsuarioModel u) {
        GeneratedKeyHolder chave = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO usuarios (nome, email, senha_hash, senha_provisoria, senha_provisoria_expira_em, perfil, ativo,"
                            + " email_cif, email_idx) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, u.getNome());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getSenhaHash());
            ps.setBoolean(4, u.isSenhaProvisoria());
            ps.setObject(5, u.getSenhaProvisoriaExpiraEm());
            ps.setString(6, u.getPerfil().name());
            ps.setBoolean(7, u.isAtivo());
            ps.setString(8, cifrador.cifrar(u.getEmail()));
            ps.setString(9, cifrador.indice(CONTEXTO_EMAIL, u.getEmail()));
            return ps;
        }, chave);
        u.setId(((Number) chave.getKeys().get("id")).longValue());
        return u;
    }

    @Override
    public void atualizar(UsuarioModel u) {
        jdbc.update("UPDATE usuarios SET nome = ?, email = ?, email_cif = ?, email_idx = ?, senha_hash = ?,"
                + " senha_provisoria = ?, ativo = ? WHERE id = ?", u.getNome(), u.getEmail(), cifrador.cifrar(u.getEmail()),
                cifrador.indice(CONTEXTO_EMAIL, u.getEmail()), u.getSenhaHash(), u.isSenhaProvisoria(), u.isAtivo(),
                u.getId());
    }

    @Override
    public void definirSenha(Long id, String senhaHash, boolean provisoria, OffsetDateTime expiraEm) {
        jdbc.update("UPDATE usuarios SET senha_hash = ?, senha_provisoria = ?, senha_provisoria_expira_em = ?,"
                + " tentativas_falhas = 0, bloqueado_ate = NULL WHERE id = ?", senhaHash, provisoria, expiraEm, id);
    }

    @Override
    public List<UsuarioModel> listarParaGestao(Long logadoId) {
        return jdbc.query(getSelectSql() + " ORDER BY (id = ?) DESC, data_hora_criacao, id", mapper, logadoId);
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE usuarios SET ativo = ? WHERE id = ?", ativo, id);
    }

    @Override
    public Optional<UsuarioModel> buscarPorEmail(String email) {
        List<String> indices = cifrador.indices(CONTEXTO_EMAIL, email);
        if (indices.isEmpty()) {
            return Optional.empty();
        }
        String marcas = String.join(", ", java.util.Collections.nCopies(indices.size(), "?"));
        // reserva até a contração: linha ainda sem índice (anterior ao preenchimento) é achada pelo e-mail em claro
        List<Object> args = new java.util.ArrayList<>(indices);
        args.add(email);
        return jdbc.query(getSelectSql() + " WHERE email_idx IN (" + marcas + ") OR (email_idx IS NULL AND email = ?)", mapper,
                args.toArray()).stream().findFirst();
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
