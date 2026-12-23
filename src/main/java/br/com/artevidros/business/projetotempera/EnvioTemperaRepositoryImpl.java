package br.com.artevidros.business.projetotempera;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class EnvioTemperaRepositoryImpl implements IEnvioTemperaRepository {

    private static final RowMapper<EnvioTemperaModel> MAPPER = (rs, n) -> {
        EnvioTemperaModel e = new EnvioTemperaModel();
        e.setId(rs.getLong("id"));
        e.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        e.setAtivo(rs.getBoolean("ativo"));
        e.setOrcamentoId(rs.getLong("orcamento_id"));
        e.setFornecedorId(rs.getObject("fornecedor_id", Long.class));
        e.setCanal(CanalEnvio.valueOf(rs.getString("canal")));
        e.setEnviadoEm(rs.getObject("enviado_em", OffsetDateTime.class));
        e.setUsuarioId(rs.getLong("usuario_id"));
        return e;
    };

    private final JdbcTemplate jdbc;

    public EnvioTemperaRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public EnvioTemperaModel inserir(EnvioTemperaModel e) {
        return jdbc.queryForObject("INSERT INTO envios_tempera (orcamento_id, fornecedor_id, canal, usuario_id)"
                + " VALUES (?, ?, ?, ?) RETURNING *", MAPPER, e.getOrcamentoId(), e.getFornecedorId(),
                e.getCanal().name(), e.getUsuarioId());
    }

    @Override
    public List<EnvioTemperaModel> doOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM envios_tempera WHERE orcamento_id = ? ORDER BY enviado_em DESC, id DESC",
                MAPPER, orcamentoId);
    }

    @Override
    public boolean existeParaOrcamento(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM envios_tempera WHERE orcamento_id = ?)", Boolean.class, orcamentoId));
    }
}
