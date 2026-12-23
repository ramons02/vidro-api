package br.com.artevidros.business.materiais;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class MaterialRepositoryImpl extends AbstractRepository<MaterialModel> implements IMaterialRepository {

    private static final RowMapper<MaterialModel> MAPPER = (rs, n) -> {
        MaterialModel m = new MaterialModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setNome(rs.getString("nome"));
        m.setNomeBusca(rs.getString("nome_busca"));
        m.setCategoria(CategoriaMaterial.valueOf(rs.getString("categoria")));
        m.setUnidade(UnidadeMaterial.valueOf(rs.getString("unidade")));
        m.setPreco(rs.getObject("preco", BigDecimal.class));
        m.setPrecoAtualizadoEm(rs.getObject("preco_atualizado_em", OffsetDateTime.class));
        m.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        m.setEspessuraMm(rs.getObject("espessura_mm", Integer.class));
        m.setTemperado(rs.getBoolean("temperado"));
        m.setFornecedorId(rs.getObject("fornecedor_id", Long.class));
        m.setFornecedorNome(rs.getString("fornecedor_nome"));
        m.setFornecedorAtivo(rs.getObject("fornecedor_ativo", Boolean.class));
        return m;
    };

    /** Material com o nome e a situação do fornecedor vinculado (HU-21), sem consulta por linha. */
    private static final String SELECT = "SELECT materiais.*,"
            + " (SELECT f.nome FROM fornecedores f WHERE f.id = materiais.fornecedor_id) AS fornecedor_nome,"
            + " (SELECT f.ativo FROM fornecedores f WHERE f.id = materiais.fornecedor_id) AS fornecedor_ativo"
            + " FROM materiais";

    public MaterialRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "materiais";
    }

    @Override
    protected RowMapper<MaterialModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    protected String getSelectSql() {
        return SELECT;
    }

    @Override
    public List<MaterialModel> listarTodos() {
        return buscar(null, null, false);
    }

    @Override
    public List<MaterialModel> listarTodosIncluindoInativos() {
        return buscar(null, null, true);
    }

    @Override
    public List<MaterialModel> buscar(String termo, CategoriaMaterial categoria, boolean incluirInativos) {
        StringBuilder sql = new StringBuilder(getSelectSql()).append(" WHERE ").append(incluirInativos ? "true" : "ativo = true");
        List<Object> args = new ArrayList<>();
        if (termo != null && !termo.isEmpty()) {
            sql.append(" AND nome_busca LIKE ? ESCAPE '\\'");
            args.add("%" + termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        if (categoria != null) {
            sql.append(" AND categoria = ?");
            args.add(categoria.name());
        }
        sql.append(" ORDER BY nome_busca, id");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    @Override
    public MaterialModel salvar(MaterialModel m) {
        Long id = jdbc.queryForObject(
                "INSERT INTO materiais (nome, nome_busca, categoria, unidade, preco, ativo, espessura_mm, temperado,"
                        + " fornecedor_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, m.getNome(), m.getNomeBusca(), m.getCategoria().name(), m.getUnidade().name(), m.getPreco(),
                m.isAtivo(), m.getEspessuraMm(), m.isTemperado(), m.getFornecedorId());
        m.setId(id);
        return m;
    }

    @Override
    public void atualizar(MaterialModel m) {
        jdbc.update("UPDATE materiais SET nome = ?, nome_busca = ?, categoria = ?, unidade = ?, preco = ?,"
                + " preco_atualizado_em = ?, espessura_mm = ?, temperado = ?, fornecedor_id = ?, atualizado_em = now()"
                + " WHERE id = ?",
                m.getNome(), m.getNomeBusca(), m.getCategoria().name(), m.getUnidade().name(), m.getPreco(),
                m.getPrecoAtualizadoEm(), m.getEspessuraMm(), m.isTemperado(), m.getFornecedorId(), m.getId());
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE materiais SET ativo = ?, atualizado_em = now() WHERE id = ?", ativo, id);
    }

    @Override
    public void apagar(Long id) {
        jdbc.update("DELETE FROM materiais WHERE id = ?", id);
    }
}
