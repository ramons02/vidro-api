package br.com.artevidros.business.clientes;

import br.com.artevidros.core.repositories.AbstractRepository;
import br.com.artevidros.core.seguranca.CifradorCampo;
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

    static final String CONTEXTO_DOCUMENTO = "cliente.documento";

    private final CifradorCampo cifrador;
    private final RowMapper<ClienteModel> mapper = this::mapear;

    private ClienteModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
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
        c.setDocumento(cifrador.decifrar(rs.getString("documento")));
        c.setNumero(cifrador.decifrar(rs.getString("numero")));
        c.setBairro(cifrador.decifrar(rs.getString("bairro")));
        c.setUf(rs.getString("uf"));
        c.setCep(cifrador.decifrar(rs.getString("cep")));
        c.setIdLocal(rs.getObject("id_local", UUID.class));
        c.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        return c;
    }

    public ClienteRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        super(jdbc);
        this.cifrador = cifrador;
    }

    @Override
    protected String getTableName() {
        return "clientes";
    }

    @Override
    protected RowMapper<ClienteModel> getRowMapper() {
        return mapper;
    }

    @Override
    public List<ClienteModel> listarTodos() {
        return jdbc.query(getSelectSql() + " WHERE ativo = true ORDER BY nome_busca, id", mapper);
    }

    @Override
    public List<ClienteModel> listarTodosIncluindoInativos() {
        return jdbc.query(getSelectSql() + " ORDER BY nome_busca, id", mapper);
    }

    @Override
    public List<ClienteModel> buscar(String termoNome, String digitos, String indiceDocumento, boolean incluirDesativados) {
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
            if (indiceDocumento != null) {
                sql.append(" OR documento_idx = ?");
                args.add(indiceDocumento);
            }
            sql.append(")");
        }
        sql.append(" ORDER BY nome_busca, id");
        return jdbc.query(sql.toString(), mapper, args.toArray());
    }

    private static String escaparLike(String termo) {
        return termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    @Override
    public Optional<ClienteModel> buscarPorIdLocal(UUID idLocal) {
        return jdbc.query(getSelectSql() + " WHERE id_local = ?", mapper, idLocal).stream().findFirst();
    }

    @Override
    public ClienteModel salvar(ClienteModel c) {
        Long id = jdbc.queryForObject(
                "INSERT INTO clientes (nome, nome_busca, telefone, email, endereco, cidade, id_local, ativo,"
                        + " documento, documento_idx, numero, bairro, uf, cep)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, c.getNome(), c.getNomeBusca(), c.getTelefone(), c.getEmail(), c.getEndereco(), c.getCidade(),
                c.getIdLocal(), c.isAtivo(), cifrador.cifrar(c.getDocumento()), indiceDocumento(c),
                cifrador.cifrar(c.getNumero()), cifrador.cifrar(c.getBairro()), c.getUf(), cifrador.cifrar(c.getCep()));
        c.setId(id);
        return c;
    }

    @Override
    public void atualizar(ClienteModel c) {
        jdbc.update("UPDATE clientes SET nome = ?, nome_busca = ?, telefone = ?, email = ?, endereco = ?, cidade = ?,"
                + " documento = ?, documento_idx = ?, numero = ?, bairro = ?, uf = ?, cep = ?,"
                + " atualizado_em = now() WHERE id = ?", c.getNome(), c.getNomeBusca(), c.getTelefone(), c.getEmail(),
                c.getEndereco(), c.getCidade(), cifrador.cifrar(c.getDocumento()), indiceDocumento(c),
                cifrador.cifrar(c.getNumero()), cifrador.cifrar(c.getBairro()), c.getUf(), cifrador.cifrar(c.getCep()),
                c.getId());
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE clientes SET ativo = ?, atualizado_em = now() WHERE id = ?", ativo, id);
    }

    @Override
    public void apagar(Long id) {
        jdbc.update("DELETE FROM clientes WHERE id = ?", id);
    }

    private String indiceDocumento(ClienteModel c) {
        return cifrador.indice(CONTEXTO_DOCUMENTO, c.getDocumento());
    }
}
