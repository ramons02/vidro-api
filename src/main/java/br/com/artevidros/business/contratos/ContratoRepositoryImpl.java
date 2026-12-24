package br.com.artevidros.business.contratos;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import br.com.artevidros.core.seguranca.CifradorCampo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ContratoRepositoryImpl implements IContratoRepository {
    private final CifradorCampo cifrador;
    private final RowMapper<ContratoModel> mapper = this::mapear;

    private ContratoModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        ContratoModel c = new ContratoModel();
        c.setId(rs.getLong("id"));
        c.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        c.setAtivo(rs.getBoolean("ativo"));
        c.setOrcamentoId(rs.getLong("orcamento_id"));
        c.setModeloId(rs.getLong("modelo_id"));
        c.setNumeroOrcamento(rs.getString("numero_orcamento"));
        c.setContratanteNome(cifrador.ler(rs.getString("contratante_nome_cif"), rs.getString("contratante_nome")));
        c.setContratanteComplemento(cifrador.ler(rs.getString("contratante_complemento_cif"),
                rs.getString("contratante_complemento")));
        c.setTitulo(rs.getString("titulo"));
        c.setTexto(cifrador.ler(rs.getString("texto_cif"), rs.getString("texto")));
        c.setValorTotal(rs.getBigDecimal("valor_total"));
        c.setEntradaPercentual(rs.getBigDecimal("entrada_percentual"));
        c.setValorEntrada(rs.getBigDecimal("valor_entrada"));
        c.setPrazoDiasUteis(rs.getInt("prazo_dias_uteis"));
        c.setGarantiaMeses(rs.getInt("garantia_meses"));
        c.setEmitidoEm(rs.getObject("emitido_em", LocalDate.class));
        c.setUsuarioId(rs.getLong("usuario_id"));
        return c;
    }

    private final JdbcTemplate jdbc;

    public ContratoRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public Optional<ContratoModel> buscarPorId(long id) {
        return jdbc.query("SELECT * FROM contratos WHERE id = ?", mapper, id).stream().findFirst();
    }

    @Override
    public Optional<ContratoModel> buscarVigentePorOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM contratos WHERE orcamento_id = ? AND ativo", mapper, orcamentoId).stream()
                .findFirst();
    }

    @Override
    public void travarOrcamento(long orcamentoId) {
        jdbc.query("SELECT pg_advisory_xact_lock(?)", rs -> {}, orcamentoId);
    }

    @Override
    public long substituirVigente(ContratoModel c) {
        jdbc.update("UPDATE contratos SET ativo = false WHERE orcamento_id = ? AND ativo", c.getOrcamentoId());
        return jdbc.queryForObject("INSERT INTO contratos (orcamento_id, modelo_id, numero_orcamento, contratante_nome,"
                + " contratante_complemento, titulo, texto, valor_total, entrada_percentual, valor_entrada,"
                + " prazo_dias_uteis, garantia_meses, emitido_em, usuario_id, contratante_nome_cif,"
                + " contratante_complemento_cif, texto_cif)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id", Long.class, c.getOrcamentoId(),
                c.getModeloId(), c.getNumeroOrcamento(), c.getContratanteNome(), c.getContratanteComplemento(),
                c.getTitulo(), c.getTexto(), c.getValorTotal(), c.getEntradaPercentual(), c.getValorEntrada(),
                c.getPrazoDiasUteis(), c.getGarantiaMeses(), c.getEmitidoEm(), c.getUsuarioId(),
                cifrador.cifrar(c.getContratanteNome()), cifrador.cifrar(c.getContratanteComplemento()),
                cifrador.cifrar(c.getTexto()));
    }
}
