package br.com.artevidros.business.contratos;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class ModeloContratoRepositoryImpl implements IModeloContratoRepository {
    private static final RowMapper<ModeloContratoModel> MAPPER = (rs, n) -> {
        ModeloContratoModel m = new ModeloContratoModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setVersao(rs.getInt("versao"));
        m.setTitulo(rs.getString("titulo"));
        m.setTexto(rs.getString("texto"));
        m.setEntradaPercentual(rs.getBigDecimal("entrada_percentual"));
        m.setPrazoDiasUteis(rs.getInt("prazo_dias_uteis"));
        m.setGarantiaMeses(rs.getInt("garantia_meses"));
        m.setExemplo(rs.getBoolean("exemplo"));
        long usuario = rs.getLong("usuario_id");
        m.setUsuarioId(rs.wasNull() ? null : usuario);
        return m;
    };

    private final JdbcTemplate jdbc;

    public ModeloContratoRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ModeloContratoModel> buscarVigente() {
        return jdbc.query("SELECT * FROM modelos_contrato WHERE ativo", MAPPER).stream().findFirst();
    }

    @Override
    public Optional<ModeloContratoModel> buscarPorId(long id) {
        return jdbc.query("SELECT * FROM modelos_contrato WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    @Transactional
    public ModeloContratoModel salvarNovaVersao(ModeloContratoModel novo) {
        // serializa duas edições simultâneas do modelo
        jdbc.query("SELECT pg_advisory_xact_lock(27001)", rs -> {});
        jdbc.update("UPDATE modelos_contrato SET ativo = false WHERE ativo");
        Long id = jdbc.queryForObject("INSERT INTO modelos_contrato (versao, titulo, texto, entrada_percentual,"
                + " prazo_dias_uteis, garantia_meses, exemplo, usuario_id)"
                + " VALUES ((SELECT COALESCE(MAX(versao), 0) + 1 FROM modelos_contrato), ?, ?, ?, ?, ?, false, ?)"
                + " RETURNING id", Long.class, novo.getTitulo(), novo.getTexto(), novo.getEntradaPercentual(),
                novo.getPrazoDiasUteis(), novo.getGarantiaMeses(), novo.getUsuarioId());
        return buscarPorId(id).orElseThrow();
    }
}
