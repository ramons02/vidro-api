package br.com.artevidros.business.fornecedores;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class FornecedorRepositoryImpl extends AbstractRepository<FornecedorModel> implements IFornecedorRepository {

    /** Uso do fornecedor: material ativo vinculado mais envios de têmpera. A mesma regra na lista e em contarUsos. */
    private static final String USOS = "((SELECT count(*) FROM materiais m WHERE m.fornecedor_id = f.id AND m.ativo)"
            + " + (SELECT count(*) FROM envios_tempera e WHERE e.fornecedor_id = f.id))";
    private static final String SELECT = "SELECT f.*, " + USOS + " AS usos,"
            + " (SELECT string_agg(c.categoria, ',') FROM fornecedor_categorias c WHERE c.fornecedor_id = f.id) AS cats"
            + " FROM fornecedores f";

    private static final RowMapper<FornecedorModel> MAPPER = (rs, n) -> {
        FornecedorModel m = new FornecedorModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setNome(rs.getString("nome"));
        m.setTelefone(rs.getString("telefone"));
        m.setWhatsapp(rs.getString("whatsapp"));
        m.setDescricao(rs.getString("descricao"));
        m.setPrazoMedioDias(rs.getInt("prazo_medio_dias"));
        m.setUsos(rs.getLong("usos"));
        Set<CategoriaFornecedor> cats = EnumSet.noneOf(CategoriaFornecedor.class);
        String texto = rs.getString("cats");
        if (texto != null) {
            for (String c : texto.split(",")) {
                cats.add(CategoriaFornecedor.valueOf(c));
            }
        }
        m.setCategorias(cats);
        return m;
    };

    public FornecedorRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "fornecedores";
    }

    @Override
    protected RowMapper<FornecedorModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    protected String getSelectSql() {
        return SELECT;
    }

    @Override
    public Optional<FornecedorModel> buscarPorId(Long id) {
        return jdbc.query(SELECT + " WHERE f.id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<FornecedorModel> listarTodos() {
        return buscar(null, null, false);
    }

    @Override
    public List<FornecedorModel> listarTodosIncluindoInativos() {
        return buscar(null, null, true);
    }

    @Override
    public List<FornecedorModel> buscar(String termo, CategoriaFornecedor categoria, boolean incluirInativos) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE ").append(incluirInativos ? "true" : "f.ativo");
        List<Object> args = new ArrayList<>();
        if (termo != null && !termo.isEmpty()) {
            sql.append(" AND lower(f.nome) LIKE ? ESCAPE '\\'");
            args.add("%" + termo.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        if (categoria != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM fornecedor_categorias c WHERE c.fornecedor_id = f.id AND c.categoria = ?)");
            args.add(categoria.name());
        }
        sql.append(" ORDER BY lower(f.nome), f.id");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    @Override
    public boolean existeNomeAtivo(String nome, Long ignorarId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM fornecedores WHERE ativo AND lower(btrim(nome)) = lower(btrim(?))"
                        + " AND id <> ?)", Boolean.class, nome, ignorarId == null ? -1L : ignorarId));
    }

    @Override
    @Transactional
    public FornecedorModel salvar(FornecedorModel m) {
        Long id = jdbc.queryForObject("INSERT INTO fornecedores (nome, telefone, whatsapp, descricao, prazo_medio_dias, ativo)"
                + " VALUES (?, ?, ?, ?, ?, ?) RETURNING id", Long.class, m.getNome(), m.getTelefone(), m.getWhatsapp(),
                m.getDescricao(), m.getPrazoMedioDias(), m.isAtivo());
        m.setId(id);
        gravarCategorias(id, m.getCategorias());
        return m;
    }

    @Override
    @Transactional
    public void atualizar(FornecedorModel m) {
        jdbc.update("UPDATE fornecedores SET nome = ?, telefone = ?, whatsapp = ?, descricao = ?, prazo_medio_dias = ?"
                + " WHERE id = ?", m.getNome(), m.getTelefone(), m.getWhatsapp(), m.getDescricao(),
                m.getPrazoMedioDias(), m.getId());
        jdbc.update("DELETE FROM fornecedor_categorias WHERE fornecedor_id = ?", m.getId());
        gravarCategorias(m.getId(), m.getCategorias());
    }

    private void gravarCategorias(Long id, Set<CategoriaFornecedor> categorias) {
        for (CategoriaFornecedor c : categorias) {
            jdbc.update("INSERT INTO fornecedor_categorias (fornecedor_id, categoria) VALUES (?, ?)", id, c.name());
        }
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE fornecedores SET ativo = ? WHERE id = ?", ativo, id);
    }

    @Override
    public long contarUsos(long id) {
        return jdbc.queryForObject("SELECT " + USOS + " FROM fornecedores f WHERE f.id = ?", Long.class, id);
    }
}
