package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.repositories.AbstractRepository;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AgendamentoRepositoryImpl extends AbstractRepository<AgendamentoModel> implements IAgendamentoRepository {
    private static final String SELECT_LINHA = "SELECT a.*, c.nome AS cliente_nome, c.nome_cif AS cliente_nome_cif, o.numero AS orcamento_numero"
            + " FROM agendamentos a JOIN clientes c ON c.id = a.cliente_id"
            + " LEFT JOIN orcamentos o ON o.id = a.orcamento_id WHERE a.ativo";
    private static final String ORDEM = " ORDER BY a.data, a.hora, a.id";

    private final CifradorCampo cifrador;
    private final RowMapper<AgendamentoModel> mapper = this::mapear;
    private final RowMapper<Linha> linha = this::mapearLinha;

    private AgendamentoModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        AgendamentoModel m = new AgendamentoModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setTipo(TipoAgendamento.valueOf(rs.getString("tipo")));
        m.setClienteId(rs.getLong("cliente_id"));
        long orcamento = rs.getLong("orcamento_id");
        m.setOrcamentoId(rs.wasNull() ? null : orcamento);
        m.setData(rs.getObject("data", LocalDate.class));
        m.setHora(rs.getObject("hora", LocalTime.class));
        m.setEndereco(cifrador.ler(rs.getString("endereco_cif"), rs.getString("endereco")));
        m.setObservacao(cifrador.ler(rs.getString("observacao_cif"), rs.getString("observacao")));
        m.setSituacao(SituacaoAgendamento.valueOf(rs.getString("situacao")));
        m.setCanceladoEm(rs.getObject("cancelado_em", OffsetDateTime.class));
        m.setUsuarioId(rs.getLong("usuario_id"));
        return m;
    }

    private Linha mapearLinha(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        int numero = rs.getInt("orcamento_numero");
        boolean semNumero = rs.wasNull();
        return new Linha(mapear(rs, n), cifrador.ler(rs.getString("cliente_nome_cif"), rs.getString("cliente_nome")),
                semNumero ? null : numero);
    }

    public AgendamentoRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        super(jdbc);
        this.cifrador = cifrador;
    }

    @Override
    protected String getTableName() {
        return "agendamentos";
    }

    @Override
    protected RowMapper<AgendamentoModel> getRowMapper() {
        return mapper;
    }

    @Override
    public AgendamentoModel salvar(AgendamentoModel m) {
        m.setId(jdbc.queryForObject("INSERT INTO agendamentos (tipo, cliente_id, orcamento_id, data, hora, endereco,"
                + " observacao, situacao, usuario_id, endereco_cif, observacao_cif)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id", Long.class,
                m.getTipo().name(), m.getClienteId(), m.getOrcamentoId(), m.getData(), m.getHora(), m.getEndereco(),
                m.getObservacao(), m.getSituacao().name(), m.getUsuarioId(), cifrador.cifrar(m.getEndereco()),
                cifrador.cifrar(m.getObservacao())));
        return m;
    }

    @Override
    public void atualizar(AgendamentoModel m) {
        jdbc.update("UPDATE agendamentos SET tipo = ?, cliente_id = ?, orcamento_id = ?, data = ?, hora = ?,"
                + " endereco = ?, observacao = ?, endereco_cif = ?, observacao_cif = ? WHERE id = ?", m.getTipo().name(),
                m.getClienteId(), m.getOrcamentoId(), m.getData(), m.getHora(), m.getEndereco(), m.getObservacao(),
                cifrador.cifrar(m.getEndereco()), cifrador.cifrar(m.getObservacao()), m.getId());
    }

    @Override
    public Optional<Linha> linhaPorId(long id) {
        return jdbc.query(SELECT_LINHA.replace("WHERE a.ativo", "WHERE a.id = ?"), linha, id).stream().findFirst();
    }

    @Override
    public List<Linha> listar(Filtro f) {
        StringBuilder sql = new StringBuilder(SELECT_LINHA);
        List<Object> args = new ArrayList<>();
        if (!f.incluirCancelados()) {
            sql.append(" AND a.situacao = 'AGENDADO'");
        }
        if (f.orcamentoId() != null) {
            sql.append(" AND a.orcamento_id = ?");
            args.add(f.orcamentoId());
        }
        if (f.de() != null) {
            sql.append(" AND a.data >= ?");
            args.add(f.de());
        }
        if (f.ate() != null) {
            sql.append(" AND a.data <= ?");
            args.add(f.ate());
        }
        sql.append(ORDEM).append(" LIMIT ?");
        args.add(f.limite());
        return jdbc.query(sql.toString(), linha, args.toArray());
    }

    @Override
    public List<Linha> proximos(LocalDate data, LocalTime hora, int limite) {
        return jdbc.query(SELECT_LINHA + " AND a.situacao = 'AGENDADO' AND (a.data > ? OR (a.data = ? AND a.hora >= ?))"
                + ORDEM + " LIMIT ?", linha, data, data, hora, limite);
    }

    @Override
    public boolean existeNoHorario(LocalDate data, LocalTime hora, Long exceto) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM agendamentos WHERE ativo"
                + " AND situacao = 'AGENDADO' AND data = ? AND hora = ? AND id <> ?)", Boolean.class, data, hora,
                exceto == null ? -1L : exceto));
    }

    @Override
    public boolean clienteAtivo(long clienteId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM clientes WHERE id = ? AND ativo)",
                Boolean.class, clienteId));
    }

    @Override
    public Optional<OrcamentoRef> orcamento(long orcamentoId) {
        return jdbc.query("SELECT id, cliente_id, status FROM orcamentos WHERE id = ?",
                (rs, n) -> new OrcamentoRef(rs.getLong("id"), rs.getLong("cliente_id"), rs.getString("status")),
                orcamentoId).stream().findFirst();
    }

    @Override
    public void cancelar(long id) {
        jdbc.update("UPDATE agendamentos SET situacao = 'CANCELADO', cancelado_em = now() WHERE id = ?", id);
    }
}
