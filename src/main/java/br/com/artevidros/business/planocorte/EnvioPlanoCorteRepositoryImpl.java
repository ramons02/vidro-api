package br.com.artevidros.business.planocorte;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class EnvioPlanoCorteRepositoryImpl implements IEnvioPlanoCorteRepository {

    private static final RowMapper<EnvioPlanoCorteModel> MAPPER = (rs, n) -> {
        EnvioPlanoCorteModel e = new EnvioPlanoCorteModel();
        e.setId(rs.getLong("id"));
        e.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        e.setAtivo(rs.getBoolean("ativo"));
        e.setOrcamentoId(rs.getLong("orcamento_id"));
        e.setEnviadoEm(rs.getObject("enviado_em", OffsetDateTime.class));
        e.setUsuarioId(rs.getLong("usuario_id"));
        return e;
    };

    private final JdbcTemplate jdbc;

    public EnvioPlanoCorteRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public EnvioPlanoCorteModel inserir(EnvioPlanoCorteModel e) {
        return jdbc.queryForObject("INSERT INTO envios_plano_corte (orcamento_id, usuario_id) VALUES (?, ?) RETURNING *",
                MAPPER, e.getOrcamentoId(), e.getUsuarioId());
    }

    @Override
    public List<EnvioPlanoCorteModel> doOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM envios_plano_corte WHERE orcamento_id = ? ORDER BY enviado_em DESC, id DESC",
                MAPPER, orcamentoId);
    }
}
