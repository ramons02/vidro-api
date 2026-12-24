package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.repositories.AbstractRepository;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class LancamentoFinanceiroRepositoryImpl extends AbstractRepository<LancamentoFinanceiroModel>
        implements ILancamentoFinanceiroRepository {
    private static final String REALIZADO_NO_PERIODO = " l.ativo AND l.situacao = 'REALIZADO'"
            + " AND l.data_lancamento BETWEEN ? AND ?";

    private final CifradorCampo cifrador;
    private final RowMapper<LancamentoFinanceiroModel> mapper = this::mapear;

    private LancamentoFinanceiroModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        LancamentoFinanceiroModel m = new LancamentoFinanceiroModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setTipo(TipoLancamento.valueOf(rs.getString("tipo")));
        m.setSituacao(SituacaoLancamento.valueOf(rs.getString("situacao")));
        m.setDataLancamento(rs.getObject("data_lancamento", LocalDate.class));
        m.setVencimento(rs.getObject("vencimento", LocalDate.class));
        m.setValor(rs.getObject("valor", BigDecimal.class));
        m.setDescricao(cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")));
        m.setUsuarioId(rs.getLong("usuario_id"));
        return m;
    }

    public LancamentoFinanceiroRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        super(jdbc);
        this.cifrador = cifrador;
    }

    @Override
    protected String getTableName() {
        return "lancamentos_financeiros";
    }

    @Override
    protected RowMapper<LancamentoFinanceiroModel> getRowMapper() {
        return mapper;
    }

    @Override
    public LancamentoFinanceiroModel salvar(LancamentoFinanceiroModel m) {
        m.setId(jdbc.queryForObject("INSERT INTO lancamentos_financeiros (orcamento_id, tipo, situacao, data_lancamento,"
                + " vencimento, valor, descricao, usuario_id, descricao_cif) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, m.getOrcamentoId(), m.getTipo().name(), m.getSituacao().name(), m.getDataLancamento(),
                m.getVencimento(), m.getValor(), m.getDescricao(), m.getUsuarioId(), cifrador.cifrar(m.getDescricao())));
        return m;
    }

    @Override
    public void atualizar(LancamentoFinanceiroModel m) {
        jdbc.update("UPDATE lancamentos_financeiros SET orcamento_id = ?, tipo = ?, situacao = ?, data_lancamento = ?,"
                + " vencimento = ?, valor = ?, descricao = ?, descricao_cif = ? WHERE id = ?", m.getOrcamentoId(),
                m.getTipo().name(), m.getSituacao().name(), m.getDataLancamento(), m.getVencimento(), m.getValor(),
                m.getDescricao(), cifrador.cifrar(m.getDescricao()), m.getId());
    }

    @Override
    public Totais totais(LocalDate de, LocalDate ate) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(l.valor) FILTER (WHERE l.tipo = 'RECEITA'), 0) AS receitas,"
                + " COALESCE(SUM(l.valor) FILTER (WHERE l.tipo = 'DESPESA'), 0) AS despesas"
                + " FROM lancamentos_financeiros l WHERE" + REALIZADO_NO_PERIODO,
                (rs, n) -> new Totais(rs.getObject("receitas", BigDecimal.class), rs.getObject("despesas", BigDecimal.class)),
                de, ate);
    }

    @Override
    public Map<YearMonth, BigDecimal> receitaPorMes(LocalDate de, LocalDate ate) {
        Map<YearMonth, BigDecimal> mapa = new HashMap<>();
        jdbc.query("SELECT to_char(l.data_lancamento, 'YYYY-MM') AS mes, SUM(l.valor) AS soma FROM lancamentos_financeiros l"
                + " WHERE l.tipo = 'RECEITA' AND" + REALIZADO_NO_PERIODO + " GROUP BY 1",
                rs -> {
                    mapa.put(YearMonth.parse(rs.getString("mes")), rs.getObject("soma", BigDecimal.class));
                }, de, ate);
        return mapa;
    }

    @Override
    public List<LinhaObra> porObra(LocalDate de, LocalDate ate) {
        return jdbc.query("SELECT o.id, o.numero, c.nome AS cliente, c.nome_cif AS cliente_cif, o.descricao, o.descricao_cif,"
                + " COALESCE(SUM(l.valor) FILTER (WHERE l.tipo = 'RECEITA'), 0) AS receita,"
                + " COALESCE(SUM(l.valor) FILTER (WHERE l.tipo = 'DESPESA'), 0) AS custo"
                + " FROM lancamentos_financeiros l JOIN orcamentos o ON o.id = l.orcamento_id"
                + " JOIN clientes c ON c.id = o.cliente_id WHERE" + REALIZADO_NO_PERIODO
                + " GROUP BY o.id, o.numero, c.nome, c.nome_cif, o.descricao, o.descricao_cif ORDER BY o.numero",
                (rs, n) -> new LinhaObra(rs.getLong("id"), rs.getInt("numero"), cifrador.ler(rs.getString("cliente_cif"), rs.getString("cliente")),
                        cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")), rs.getObject("receita", BigDecimal.class),
                        rs.getObject("custo", BigDecimal.class)),
                de, ate);
    }

    @Override
    public List<LinhaSaldo> saldos() {
        return jdbc.query("SELECT o.id, o.numero, c.nome AS cliente, c.nome_cif AS cliente_cif, o.descricao, o.descricao_cif, o.valor_total,"
                + " COALESCE((SELECT SUM(l.valor) FROM lancamentos_financeiros l WHERE l.orcamento_id = o.id AND l.ativo"
                + " AND l.tipo = 'RECEITA' AND l.situacao = 'REALIZADO'), 0) AS recebido,"
                + " (SELECT MIN(l.vencimento) FROM lancamentos_financeiros l WHERE l.orcamento_id = o.id AND l.ativo"
                + " AND l.tipo = 'RECEITA' AND l.situacao = 'PREVISTO') AS proximo_vencimento"
                + " FROM orcamentos o JOIN clientes c ON c.id = o.cliente_id WHERE o.status = 'APROVADO' AND o.ativo"
                + " ORDER BY o.numero",
                (rs, n) -> new LinhaSaldo(rs.getLong("id"), rs.getInt("numero"), cifrador.ler(rs.getString("cliente_cif"), rs.getString("cliente")),
                        cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")), rs.getObject("valor_total", BigDecimal.class),
                        rs.getObject("recebido", BigDecimal.class), rs.getObject("proximo_vencimento", LocalDate.class)));
    }

    @Override
    public BigDecimal receitaRealizadaDaObra(long orcamentoId) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(valor), 0) FROM lancamentos_financeiros WHERE orcamento_id = ?"
                + " AND ativo AND tipo = 'RECEITA' AND situacao = 'REALIZADO'", BigDecimal.class, orcamentoId);
    }

    @Override
    public boolean existeReceitaAtiva(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM lancamentos_financeiros"
                + " WHERE orcamento_id = ? AND ativo AND tipo = 'RECEITA')", Boolean.class, orcamentoId));
    }

    @Override
    public List<LancamentoFinanceiroModel> daObra(long orcamentoId) {
        return jdbc.query("SELECT * FROM lancamentos_financeiros WHERE orcamento_id = ? AND ativo"
                + " ORDER BY COALESCE(data_lancamento, vencimento), id", mapper, orcamentoId);
    }

    @Override
    public Totais totaisDaObra(long orcamentoId) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(valor) FILTER (WHERE tipo = 'RECEITA'), 0) AS receitas,"
                + " COALESCE(SUM(valor) FILTER (WHERE tipo = 'DESPESA'), 0) AS despesas FROM lancamentos_financeiros"
                + " WHERE orcamento_id = ? AND ativo AND situacao = 'REALIZADO'",
                (rs, n) -> new Totais(rs.getObject("receitas", BigDecimal.class), rs.getObject("despesas", BigDecimal.class)),
                orcamentoId);
    }
}
