package br.com.artevidros.business.planocorte;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ParametrosProducaoRepositoryImpl implements IParametrosProducaoRepository {

    private static final RowMapper<ParametrosProducaoModel> MAPPER = (rs, n) -> {
        ParametrosProducaoModel p = new ParametrosProducaoModel();
        p.setId(rs.getLong("id"));
        p.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        p.setAtivo(rs.getBoolean("ativo"));
        p.setComprimentoBarraCm(rs.getBigDecimal("comprimento_barra_cm"));
        p.setPerdaSerraCm(rs.getBigDecimal("perda_serra_cm"));
        p.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        return p;
    };

    private final JdbcTemplate jdbc;

    public ParametrosProducaoRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ParametrosProducaoModel buscar() {
        return jdbc.queryForObject("SELECT * FROM parametros_producao WHERE id = 1", MAPPER);
    }

    @Override
    public ParametrosProducaoModel atualizar(BigDecimal comprimentoBarraCm, BigDecimal perdaSerraCm) {
        return jdbc.queryForObject("UPDATE parametros_producao SET comprimento_barra_cm = ?, perda_serra_cm = ?,"
                + " atualizado_em = now() WHERE id = 1 RETURNING *", MAPPER, comprimentoBarraCm, perdaSerraCm);
    }
}
