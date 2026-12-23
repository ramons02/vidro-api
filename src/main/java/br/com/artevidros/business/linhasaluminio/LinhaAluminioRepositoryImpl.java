package br.com.artevidros.business.linhasaluminio;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class LinhaAluminioRepositoryImpl extends AbstractRepository<LinhaAluminioModel>
        implements ILinhaAluminioRepository {

    private static final RowMapper<LinhaAluminioModel> MAPPER = (rs, n) -> {
        LinhaAluminioModel l = new LinhaAluminioModel();
        l.setId(rs.getLong("id"));
        l.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        l.setDataHoraAtualizacao(rs.getObject("data_hora_atualizacao", OffsetDateTime.class));
        l.setAtivo(rs.getBoolean("ativo"));
        l.setNome(rs.getString("nome"));
        l.setPrecoMetro(rs.getObject("preco_metro", BigDecimal.class));
        l.setTrespasseCm(rs.getObject("trespasse_cm", BigDecimal.class));
        l.setDescontoAlturaCm(rs.getObject("desconto_altura_cm", BigDecimal.class));
        l.setDescontoVidroLarguraCm(rs.getObject("desconto_vidro_largura_cm", BigDecimal.class));
        l.setDescontoVidroAlturaCm(rs.getObject("desconto_vidro_altura_cm", BigDecimal.class));
        return l;
    };

    public LinhaAluminioRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "linhas_aluminio";
    }

    @Override
    protected RowMapper<LinhaAluminioModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    public List<LinhaAluminioModel> listarTodos() {
        return jdbc.query(getSelectSql() + " WHERE ativo = true ORDER BY lower(nome), id", MAPPER);
    }

    @Override
    public List<LinhaAluminioModel> listarTodosIncluindoInativos() {
        return jdbc.query(getSelectSql() + " ORDER BY lower(nome), id", MAPPER);
    }

    @Override
    public LinhaAluminioModel salvar(LinhaAluminioModel l) {
        Long id = jdbc.queryForObject(
                "INSERT INTO linhas_aluminio (nome, preco_metro, trespasse_cm, desconto_altura_cm, ativo,"
                        + " desconto_vidro_largura_cm, desconto_vidro_altura_cm) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, l.getNome(), l.getPrecoMetro(), l.getTrespasseCm(), l.getDescontoAlturaCm(), l.isAtivo(),
                l.getDescontoVidroLarguraCm(), l.getDescontoVidroAlturaCm());
        l.setId(id);
        return l;
    }

    @Override
    public void atualizar(LinhaAluminioModel l) {
        jdbc.update("UPDATE linhas_aluminio SET nome = ?, preco_metro = ?, trespasse_cm = ?, desconto_altura_cm = ?,"
                + " desconto_vidro_largura_cm = ?, desconto_vidro_altura_cm = ?, data_hora_atualizacao = now()"
                + " WHERE id = ?", l.getNome(), l.getPrecoMetro(), l.getTrespasseCm(), l.getDescontoAlturaCm(),
                l.getDescontoVidroLarguraCm(), l.getDescontoVidroAlturaCm(), l.getId());
    }
}
