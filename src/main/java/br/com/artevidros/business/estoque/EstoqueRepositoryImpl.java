package br.com.artevidros.business.estoque;

import br.com.artevidros.business.materiais.UnidadeMaterial;
import br.com.artevidros.core.repositories.AbstractRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class EstoqueRepositoryImpl extends AbstractRepository<EstoqueItemModel> implements IEstoqueRepository {
    private static final String BAIXO = "(e.quantidade_minima > 0 AND e.quantidade <= e.quantidade_minima)";
    private static final String SELECT = "SELECT e.*, m.nome, m.unidade, m.ativo AS material_ativo,"
            + " f.nome AS fornecedor_nome FROM estoque_itens e JOIN materiais m ON m.id = e.material_id"
            + " LEFT JOIN fornecedores f ON f.id = m.fornecedor_id";

    private static final RowMapper<EstoqueItemModel> MAPPER = (rs, n) -> {
        EstoqueItemModel m = new EstoqueItemModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setMaterialId(rs.getLong("material_id"));
        m.setQuantidade(rs.getBigDecimal("quantidade"));
        m.setQuantidadeMinima(rs.getBigDecimal("quantidade_minima"));
        m.setNome(rs.getString("nome"));
        m.setUnidade(UnidadeMaterial.valueOf(rs.getString("unidade")));
        m.setFornecedorNome(rs.getString("fornecedor_nome"));
        m.setMaterialAtivo(rs.getBoolean("material_ativo"));
        return m;
    };

    private static final RowMapper<EstoqueMovimentoModel> MAPPER_MOVIMENTO = (rs, n) -> {
        EstoqueMovimentoModel m = new EstoqueMovimentoModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setEstoqueItemId(rs.getLong("estoque_item_id"));
        m.setTipo(TipoMovimento.valueOf(rs.getString("tipo")));
        m.setQuantidade(rs.getBigDecimal("quantidade"));
        m.setSaldoApos(rs.getBigDecimal("saldo_apos"));
        m.setDataMovimento(rs.getObject("data_movimento", LocalDate.class));
        m.setObservacao(rs.getString("observacao"));
        m.setUsuarioId(rs.getLong("usuario_id"));
        return m;
    };

    public EstoqueRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "estoque_itens";
    }

    @Override
    protected RowMapper<EstoqueItemModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    protected String getSelectSql() {
        return SELECT;
    }

    @Override
    public Optional<EstoqueItemModel> buscarPorId(Long id) {
        return jdbc.query(SELECT + " WHERE e.id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<EstoqueItemModel> listarTodos() {
        return buscar(null, false, false);
    }

    @Override
    public List<EstoqueItemModel> listarTodosIncluindoInativos() {
        return buscar(null, false, true);
    }

    @Override
    public List<EstoqueItemModel> buscar(String termo, boolean somenteBaixos, boolean incluirInativos) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE ").append(incluirInativos ? "true" : "e.ativo");
        List<Object> args = new ArrayList<>();
        if (termo != null && !termo.isEmpty()) {
            sql.append(" AND m.nome_busca LIKE ? ESCAPE '\\'");
            args.add("%" + termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        if (somenteBaixos) {
            sql.append(" AND ").append(BAIXO);
        }
        sql.append(" ORDER BY m.nome_busca, e.id");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    @Override
    public EstoqueItemModel salvar(EstoqueItemModel m) {
        Long id = jdbc.queryForObject("INSERT INTO estoque_itens (material_id, quantidade_minima) VALUES (?, ?)"
                + " RETURNING id", Long.class, m.getMaterialId(), m.getQuantidadeMinima());
        m.setId(id);
        return m;
    }

    @Override
    public void atualizar(EstoqueItemModel m) {
        atualizarMinimo(m.getId(), m.getQuantidadeMinima());
    }

    @Override
    public void atualizarMinimo(long id, BigDecimal minimo) {
        jdbc.update("UPDATE estoque_itens SET quantidade_minima = ? WHERE id = ?", minimo, id);
    }

    @Override
    public Optional<MaterialBasico> buscarMaterial(long materialId) {
        return jdbc.query("SELECT id, unidade, ativo FROM materiais WHERE id = ?",
                (rs, n) -> new MaterialBasico(rs.getLong("id"), UnidadeMaterial.valueOf(rs.getString("unidade")),
                        rs.getBoolean("ativo")), materialId).stream().findFirst();
    }

    @Override
    public boolean existePorMaterial(long materialId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM estoque_itens WHERE material_id = ?)", Boolean.class, materialId));
    }

    @Override
    public long contarAtivos() {
        return jdbc.queryForObject("SELECT count(*) FROM estoque_itens e WHERE e.ativo", Long.class);
    }

    @Override
    public long contarBaixosAtivos() {
        return jdbc.queryForObject("SELECT count(*) FROM estoque_itens e WHERE e.ativo AND " + BAIXO, Long.class);
    }

    @Override
    @Transactional
    public Optional<BigDecimal> registrarMovimento(long itemId, TipoMovimento tipo, BigDecimal quantidade,
            LocalDate data, String observacao, long usuarioId) {
        String sql = tipo == TipoMovimento.ENTRADA
                ? "UPDATE estoque_itens SET quantidade = quantidade + ? WHERE id = ? AND ativo RETURNING quantidade"
                : "UPDATE estoque_itens SET quantidade = quantidade - ? WHERE id = ? AND ativo AND quantidade >= ?"
                        + " RETURNING quantidade";
        Object[] args = tipo == TipoMovimento.ENTRADA
                ? new Object[] {quantidade, itemId}
                : new Object[] {quantidade, itemId, quantidade};
        Optional<BigDecimal> saldo = jdbc.query(sql, (rs, n) -> rs.getBigDecimal(1), args).stream().findFirst();
        saldo.ifPresent(s -> jdbc.update("INSERT INTO estoque_movimentos (estoque_item_id, tipo, quantidade, saldo_apos,"
                + " data_movimento, observacao, usuario_id) VALUES (?, ?, ?, ?, ?, ?, ?)",
                itemId, tipo.name(), quantidade, s, data, observacao, usuarioId));
        return saldo;
    }

    @Override
    public List<EstoqueMovimentoModel> listarMovimentos(long itemId, int limite, int deslocamento) {
        return jdbc.query("SELECT * FROM estoque_movimentos WHERE estoque_item_id = ?"
                + " ORDER BY data_movimento DESC, id DESC LIMIT ? OFFSET ?", MAPPER_MOVIMENTO, itemId, limite,
                deslocamento);
    }
}
