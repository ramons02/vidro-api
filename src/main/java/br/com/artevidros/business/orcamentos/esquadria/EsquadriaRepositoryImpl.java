package br.com.artevidros.business.orcamentos.esquadria;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class EsquadriaRepositoryImpl implements IEsquadriaRepository {

    private static final RowMapper<ItemEsquadriaModel> MAPPER = (rs, n) -> {
        ItemEsquadriaModel e = new ItemEsquadriaModel();
        e.setId(rs.getLong("id"));
        e.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        e.setAtivo(rs.getBoolean("ativo"));
        e.setItemId(rs.getLong("item_id"));
        e.setTipologiaId(rs.getLong("tipologia_id"));
        e.setTipologiaNome(rs.getString("tipologia_nome"));
        e.setLinhaId(rs.getLong("linha_id"));
        e.setLinhaNome(rs.getString("linha_nome"));
        e.setCorId(rs.getLong("cor_id"));
        e.setCorNome(rs.getString("cor_nome"));
        e.setNumFolhas(rs.getInt("num_folhas"));
        e.setMarcoMeiaEsquadria(rs.getBoolean("marco_meia_esquadria"));
        e.setPrecoMetro(rs.getObject("preco_metro", BigDecimal.class));
        e.setTrespasseCm(rs.getObject("trespasse_cm", BigDecimal.class));
        e.setDescontoAlturaCm(rs.getObject("desconto_altura_cm", BigDecimal.class));
        e.setPerfilTotalM(rs.getObject("perfil_total_m", BigDecimal.class));
        e.setValorPerfil(rs.getObject("valor_perfil", BigDecimal.class));
        return e;
    };

    private static final RowMapper<CorteModel> CORTE_MAPPER = (rs, n) -> {
        CorteModel c = new CorteModel();
        c.setId(rs.getLong("id"));
        c.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        c.setAtivo(rs.getBoolean("ativo"));
        c.setItemId(rs.getLong("item_id"));
        c.setOrdem(rs.getInt("ordem"));
        c.setPeca(rs.getString("peca"));
        c.setPerfil(rs.getString("perfil"));
        c.setQuantidade(rs.getInt("quantidade"));
        c.setMedidaCm(rs.getObject("medida_cm", BigDecimal.class));
        c.setAnguloGraus(rs.getInt("angulo_graus"));
        return c;
    };

    private final JdbcTemplate jdbc;

    public EsquadriaRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ItemEsquadriaModel> buscarPorItem(long itemId) {
        Optional<ItemEsquadriaModel> e = jdbc
                .query("SELECT * FROM orcamento_itens_esquadria WHERE item_id = ? AND ativo = true", MAPPER, itemId)
                .stream().findFirst();
        e.ifPresent(m -> m.setCortes(jdbc.query(
                "SELECT * FROM orcamento_item_cortes WHERE item_id = ? AND ativo = true ORDER BY ordem, id", CORTE_MAPPER,
                itemId)));
        return e;
    }

    @Override
    public void substituir(long itemId, ItemEsquadriaModel e) {
        int linhas = jdbc.update("UPDATE orcamento_itens_esquadria SET ativo = true, tipologia_id = ?, tipologia_nome = ?,"
                + " linha_id = ?, linha_nome = ?, cor_id = ?, cor_nome = ?, num_folhas = ?, marco_meia_esquadria = ?,"
                + " preco_metro = ?, trespasse_cm = ?, desconto_altura_cm = ?, perfil_total_m = ?, valor_perfil = ?"
                + " WHERE item_id = ?", e.getTipologiaId(), e.getTipologiaNome(), e.getLinhaId(), e.getLinhaNome(),
                e.getCorId(), e.getCorNome(), e.getNumFolhas(), e.isMarcoMeiaEsquadria(), e.getPrecoMetro(),
                e.getTrespasseCm(), e.getDescontoAlturaCm(), e.getPerfilTotalM(), e.getValorPerfil(), itemId);
        if (linhas == 0) {
            jdbc.update("INSERT INTO orcamento_itens_esquadria (item_id, tipologia_id, tipologia_nome, linha_id,"
                    + " linha_nome, cor_id, cor_nome, num_folhas, marco_meia_esquadria, preco_metro, trespasse_cm,"
                    + " desconto_altura_cm, perfil_total_m, valor_perfil)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", itemId, e.getTipologiaId(),
                    e.getTipologiaNome(), e.getLinhaId(), e.getLinhaNome(), e.getCorId(), e.getCorNome(),
                    e.getNumFolhas(), e.isMarcoMeiaEsquadria(), e.getPrecoMetro(), e.getTrespasseCm(),
                    e.getDescontoAlturaCm(), e.getPerfilTotalM(), e.getValorPerfil());
        }
        jdbc.update("UPDATE orcamento_item_cortes SET ativo = false WHERE item_id = ? AND ativo = true", itemId);
        List<CorteModel> cortes = e.getCortes();
        for (CorteModel c : cortes) {
            jdbc.update("INSERT INTO orcamento_item_cortes (item_id, ordem, peca, perfil, quantidade, medida_cm,"
                    + " angulo_graus) VALUES (?, ?, ?, ?, ?, ?, ?)", itemId, c.getOrdem(), c.getPeca(), c.getPerfil(),
                    c.getQuantidade(), c.getMedidaCm(), c.getAnguloGraus());
        }
    }

    @Override
    public void descartar(long itemId) {
        jdbc.update("UPDATE orcamento_itens_esquadria SET ativo = false WHERE item_id = ? AND ativo = true", itemId);
        jdbc.update("UPDATE orcamento_item_cortes SET ativo = false WHERE item_id = ? AND ativo = true", itemId);
    }
}
