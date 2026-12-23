package br.com.artevidros.business.tipologias;

import br.com.artevidros.core.repositories.AbstractRepository;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class TipologiaRepositoryImpl extends AbstractRepository<TipologiaModel> implements ITipologiaRepository {

    private static final String SELECT = "SELECT t.id, t.data_hora_criacao, t.ativo, t.nome, t.categoria, t.folhas,"
            + " t.modelo, t.propria, t.linha_aluminio_id, l.nome AS linha_aluminio_nome, t.trespasse_cm,"
            + " t.desconto_altura_cm, t.meia_esquadria"
            + " FROM tipologias t LEFT JOIN linhas_aluminio l ON l.id = t.linha_aluminio_id";

    private static final RowMapper<TipologiaModel> MAPPER = (rs, n) -> {
        TipologiaModel t = new TipologiaModel();
        t.setId(rs.getLong("id"));
        t.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        t.setAtivo(rs.getBoolean("ativo"));
        t.setNome(rs.getString("nome"));
        t.setCategoria(CategoriaTipologia.valueOf(rs.getString("categoria")));
        t.setFolhas(rs.getInt("folhas"));
        t.setModelo(ModeloTipologia.valueOf(rs.getString("modelo")));
        t.setPropria(rs.getBoolean("propria"));
        t.setLinhaAluminioId(rs.getObject("linha_aluminio_id", Long.class));
        t.setLinhaAluminioNome(rs.getString("linha_aluminio_nome"));
        t.setTrespasseCm(rs.getObject("trespasse_cm", BigDecimal.class));
        t.setDescontoAlturaCm(rs.getObject("desconto_altura_cm", BigDecimal.class));
        t.setMeiaEsquadria(rs.getObject("meia_esquadria", Boolean.class));
        return t;
    };

    public TipologiaRepositoryImpl(JdbcTemplate jdbc) {
        super(jdbc);
    }

    @Override
    protected String getTableName() {
        return "tipologias";
    }

    @Override
    protected RowMapper<TipologiaModel> getRowMapper() {
        return MAPPER;
    }

    @Override
    protected String getSelectSql() {
        return SELECT;
    }

    /** Ativas: próprias primeiro (mais recentes antes), depois a biblioteca por id. */
    @Override
    public List<TipologiaModel> listarTodos() {
        return jdbc.query(SELECT + " WHERE t.ativo = true"
                + " ORDER BY t.propria DESC, CASE WHEN t.propria THEN -t.id ELSE t.id END", MAPPER);
    }

    @Override
    public List<TipologiaModel> listarTodosIncluindoInativos() {
        return jdbc.query(SELECT + " ORDER BY t.propria DESC, CASE WHEN t.propria THEN -t.id ELSE t.id END", MAPPER);
    }

    @Override
    public java.util.Optional<TipologiaModel> buscarPorId(Long id) {
        return jdbc.query(SELECT + " WHERE t.id = ?", MAPPER, id).stream().findFirst();
    }

    @Override
    public TipologiaModel salvar(TipologiaModel t) {
        Long id = jdbc.queryForObject("INSERT INTO tipologias (nome, categoria, folhas, modelo, propria,"
                + " linha_aluminio_id, trespasse_cm, desconto_altura_cm, meia_esquadria, ativo)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id", Long.class, t.getNome(),
                t.getCategoria().name(), t.getFolhas(), t.getModelo().name(), t.isPropria(), t.getLinhaAluminioId(),
                t.getTrespasseCm(), t.getDescontoAlturaCm(), t.getMeiaEsquadria(), t.isAtivo());
        t.setId(id);
        return t;
    }

    /** Tipologias não são editadas (corrige-se excluindo e cadastrando de novo). */
    @Override
    public void atualizar(TipologiaModel t) {
        throw new UnsupportedOperationException("Tipologias não são editadas");
    }
}
