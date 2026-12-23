package br.com.artevidros.business.clientes;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepositoryImpl extends AbstractRepository<ClienteModel> implements IClienteRepository {

    private static final RowMapper<ClienteModel> MAPPER = (rs, n) -> {
        ClienteModel c = new ClienteModel();
        c.setId(rs.getLong("id"));
        c.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        c.setAtivo(rs.getBoolean("ativo"));
        c.setNome(rs.getString("nome"));
        c.setNomeBusca(rs.getString("nome_busca"));
        c.setTelefone(rs.getString("telefone"));
        c.setEmail(rs.getString("email"));
        c.setEndereco(rs.getString("endereco"));
        c.setCidade(rs.getString("cidade"));
        c.setIdLocal(rs.getObject("id_local", UUID.class));
        c.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        return c;
    };

    public ClienteRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "clientes";
    }

    @Override
    protected RowMapper<ClienteModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    public List<ClienteModel> listarTodos() {
        return jdbc.query(getSelectSql() + " WHERE ativo = true ORDER BY nome_busca, id", MAPPER);
    }

    @Override
    public List<ClienteModel> listarTodosIncluindoInativos() {
        return jdbc.query(getSelectSql() + " ORDER BY nome_busca, id", MAPPER);
    }

    @Override
    public List<ClienteModel> buscar(String termoNome, String digitos, boolean incluirDesativados) {
        StringBuilder sql = new StringBuilder(getSelectSql()).append(" WHERE ");
        List<Object> args = new ArrayList<>();
        sql.append(incluirDesativados ? "true" : "ativo = true");
        if (termoNome != null && !termoNome.isEmpty()) {
            sql.append(" AND (nome_busca LIKE ? ESCAPE '\\'");
            args.add("%" + escaparLike(termoNome) + "%");
            if (digitos != null) {
                sql.append(" OR telefone LIKE ? ESCAPE '\\'");
                args.add("%" + digitos + "%");
            }
            sql.append(")");
        }
        sql.append(" ORDER BY nome_busca, id");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    private static String escaparLike(String termo) {
        return termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @Override
    public Optional<ClienteModel> buscarPorIdLocal(UUID idLocal) {
        return jdbc.query(getSelectSql() + " WHERE id_local = ?", MAPPER, idLocal).stream().findFirst();
    }

    @Override
    public ClienteModel salvar(ClienteModel c) {
        Long id = jdbc.queryForObject(
                "INSERT INTO clientes (nome, nome_busca, telefone, email, endereco, cidade, id_local, ativo)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, c.getNome(), c.getNomeBusca(), c.getTelefone(), c.getEmail(), c.getEndereco(), c.getCidade(),
                c.getIdLocal(), c.isAtivo());
        c.setId(id);
        return c;
    }

    @Override
    public void atualizar(ClienteModel c) {
        jdbc.update("UPDATE clientes SET nome = ?, nome_busca = ?, telefone = ?, email = ?, endereco = ?, cidade = ?,"
                + " atualizado_em = now() WHERE id = ?", c.getNome(), c.getNomeBusca(), c.getTelefone(), c.getEmail(),
                c.getEndereco(), c.getCidade(), c.getId());
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE clientes SET ativo = ?, atualizado_em = now() WHERE id = ?", ativo, id);
    }

    @Override
    public void apagar(Long id) {
        jdbc.update("DELETE FROM clientes WHERE id = ?", id);
    }
}
