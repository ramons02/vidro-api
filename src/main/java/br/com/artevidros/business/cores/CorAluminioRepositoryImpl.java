package br.com.artevidros.business.cores;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class CorAluminioRepositoryImpl implements ICorAluminioRepository {

    private static final RowMapper<CorAluminioModel> MAPPER = (rs, n) -> {
        CorAluminioModel c = new CorAluminioModel();
        c.setId(rs.getLong("id"));
        c.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        c.setAtivo(rs.getBoolean("ativo"));
        c.setNome(rs.getString("nome"));
        return c;
    };

    private final JdbcTemplate jdbc;

    public CorAluminioRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<CorAluminioModel> buscarPorId(long id) {
        return jdbc.query("SELECT * FROM cores_aluminio WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public List<CorAluminioModel> listarAtivas() {
        return jdbc.query("SELECT * FROM cores_aluminio WHERE ativo = true ORDER BY nome, id", MAPPER);
    }
}
