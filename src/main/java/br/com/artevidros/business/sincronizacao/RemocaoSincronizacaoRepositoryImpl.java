package br.com.artevidros.business.sincronizacao;

import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RemocaoSincronizacaoRepositoryImpl implements IRemocaoSincronizacaoRepository {
    private final JdbcTemplate jdbc;

    public RemocaoSincronizacaoRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Long> removidosDesde(String entidade, OffsetDateTime desde) {
        return jdbc.queryForList("SELECT entidade_id FROM sincronizacao_removidos WHERE entidade = ? AND removido_em > ?"
                + " ORDER BY entidade_id", Long.class, entidade, desde);
    }
}
