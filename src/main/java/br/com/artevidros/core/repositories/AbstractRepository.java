package br.com.artevidros.core.repositories;

import br.com.artevidros.core.domains.BaseModel;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/** Consultas comuns. Toda tabela tem as colunas id, data_hora_criacao e ativo. */
public abstract class AbstractRepository<T extends BaseModel> implements Repository<T> {
    protected final JdbcTemplate jdbc;

    protected AbstractRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    protected abstract String getTableName();

    protected abstract RowMapper<T> getRowMapper();

    protected String getSelectSql() {
        return "SELECT * FROM " + getTableName();
    }

    @Override
    public Optional<T> buscarPorId(Long id) {
        return jdbc.query(getSelectSql() + " WHERE id = ?", getRowMapper(), id).stream().findFirst();
    }

    @Override
    public List<T> listarTodos() {
        return jdbc.query(getSelectSql() + " WHERE ativo = true ORDER BY id", getRowMapper());
    }

    @Override
    public List<T> listarTodosIncluindoInativos() {
        return jdbc.query(getSelectSql() + " ORDER BY id", getRowMapper());
    }

    @Override
    public void deletar(Long id) {
        jdbc.update("UPDATE " + getTableName() + " SET ativo = false WHERE id = ?", id);
    }

    @Override
    public void toggleStatus(Long id) {
        jdbc.update("UPDATE " + getTableName() + " SET ativo = NOT ativo WHERE id = ?", id);
    }
}
