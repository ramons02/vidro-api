package br.com.artevidros.business.projetotempera;

import static br.com.artevidros.business.fornecedores.NormalizacaoFornecedor.formatar;

import br.com.artevidros.business.orcamentos.TipoItemOrcamento;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ProjetoTemperaRepositoryImpl implements IProjetoTemperaRepository {

    private static final String SQL_ITENS = "SELECT oi.id AS item_id, oi.tipo, oi.material_id, m.nome AS material_nome,"
            + " m.espessura_mm, m.temperado, oi.largura_cm, oi.altura_cm, oi.quantidade,"
            + " ie.num_folhas, ie.trespasse_cm, ie.desconto_altura_cm, ie.linha_nome,"
            + " l.desconto_vidro_largura_cm AS linha_folga_largura, l.desconto_vidro_altura_cm AS linha_folga_altura,"
            + " p.id AS registro_id, p.lapidacao, p.furos_quantidade, p.furo_diametro_mm, p.observacao,"
            + " p.desconto_vidro_largura_cm AS guardada_largura, p.desconto_vidro_altura_cm AS guardada_altura"
            + " FROM orcamento_itens oi"
            + " JOIN materiais m ON m.id = oi.material_id"
            + " LEFT JOIN orcamento_itens_esquadria ie ON ie.item_id = oi.id"
            + " LEFT JOIN linhas_aluminio l ON l.id = ie.linha_id"
            + " LEFT JOIN projeto_tempera_itens p ON p.orcamento_item_id = oi.id"
            + " WHERE oi.orcamento_id = ? AND oi.ativo ORDER BY oi.posicao, oi.id";

    private static final String SQL_FORNECEDOR_EXISTE = "SELECT count(*) = 3 FROM information_schema.columns"
            + " WHERE table_schema = current_schema() AND ((table_name = 'materiais' AND column_name = 'fornecedor_id')"
            + " OR (table_name = 'fornecedores' AND column_name IN ('nome', 'whatsapp')))";

    private final JdbcTemplate jdbc;
    private final br.com.artevidros.core.seguranca.CifradorCampo cifrador;

    public ProjetoTemperaRepositoryImpl(JdbcTemplate jdbc, br.com.artevidros.core.seguranca.CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public List<ItemVidroTempera> itensDoOrcamento(long orcamentoId) {
        return jdbc.query(SQL_ITENS, (rs, n) -> mapear(rs), orcamentoId);
    }

    private static ItemVidroTempera mapear(ResultSet rs) throws SQLException {
        return new ItemVidroTempera(rs.getLong("item_id"), TipoItemOrcamento.valueOf(rs.getString("tipo")),
                rs.getLong("material_id"), rs.getString("material_nome"), rs.getObject("espessura_mm", Integer.class),
                rs.getBoolean("temperado"), rs.getBigDecimal("largura_cm"), rs.getBigDecimal("altura_cm"),
                rs.getInt("quantidade"), rs.getObject("num_folhas", Integer.class), rs.getBigDecimal("trespasse_cm"),
                rs.getBigDecimal("desconto_altura_cm"), rs.getString("linha_nome"),
                rs.getBigDecimal("linha_folga_largura"), rs.getBigDecimal("linha_folga_altura"),
                rs.getObject("registro_id", Long.class), rs.getString("lapidacao"),
                rs.getObject("furos_quantidade", Integer.class), rs.getBigDecimal("furo_diametro_mm"),
                rs.getString("observacao"), rs.getBigDecimal("guardada_largura"), rs.getBigDecimal("guardada_altura"));
    }

    @Override
    public void criarRegistroSeFaltar(long itemId) {
        jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id) VALUES (?)"
                + " ON CONFLICT (orcamento_item_id) DO NOTHING", itemId);
    }

    @Override
    public void guardarFolgasSeFaltar(long itemId, BigDecimal larguraCm, BigDecimal alturaCm) {
        jdbc.update("UPDATE projeto_tempera_itens SET desconto_vidro_largura_cm = ?, desconto_vidro_altura_cm = ?,"
                + " folgas_guardadas_em = now(), atualizado_em = now()"
                + " WHERE orcamento_item_id = ? AND folgas_guardadas_em IS NULL", larguraCm, alturaCm, itemId);
    }

    @Override
    public void substituirFolgas(long itemId, BigDecimal larguraCm, BigDecimal alturaCm) {
        jdbc.update("UPDATE projeto_tempera_itens SET desconto_vidro_largura_cm = ?, desconto_vidro_altura_cm = ?,"
                + " folgas_guardadas_em = now(), atualizado_em = now() WHERE orcamento_item_id = ?", larguraCm,
                alturaCm, itemId);
    }

    @Override
    public void salvarDados(long itemId, Lapidacao lapidacao, int furos, BigDecimal diametroMm, String observacao) {
        jdbc.update("INSERT INTO projeto_tempera_itens (orcamento_item_id, lapidacao, furos_quantidade,"
                + " furo_diametro_mm, observacao) VALUES (?, ?, ?, ?, ?)"
                + " ON CONFLICT (orcamento_item_id) DO UPDATE SET lapidacao = EXCLUDED.lapidacao,"
                + " furos_quantidade = EXCLUDED.furos_quantidade, furo_diametro_mm = EXCLUDED.furo_diametro_mm,"
                + " observacao = EXCLUDED.observacao, atualizado_em = now()", itemId, lapidacao.name(), furos,
                diametroMm, observacao);
    }

    /** Mantida por segurança: sem a tabela e a coluna de fornecedores (HU-21), tudo fica sem fornecedor. O WhatsApp sai formatado. */
    private boolean cadastroDeFornecedoresExiste() {
        return Boolean.TRUE.equals(jdbc.queryForObject(SQL_FORNECEDOR_EXISTE, Boolean.class));
    }

    @Override
    public Map<Long, FornecedorTempera> fornecedoresDosMateriais(Collection<Long> materialIds) {
        if (materialIds.isEmpty() || !cadastroDeFornecedoresExiste()) {
            return Map.of();
        }
        Map<Long, FornecedorTempera> mapa = new HashMap<>();
        jdbc.query("SELECT m.id AS material_id, f.id, f.nome, f.whatsapp, f.whatsapp_cif FROM materiais m"
                + " JOIN fornecedores f ON f.id = m.fornecedor_id WHERE m.id IN (" + marcas(materialIds.size()) + ")",
                rs -> {
                    mapa.put(rs.getLong("material_id"),
                            new FornecedorTempera(rs.getLong("id"), rs.getString("nome"), formatar(cifrador.ler(rs.getString("whatsapp_cif"), rs.getString("whatsapp")))));
                }, new ArrayList<>(materialIds).toArray());
        return mapa;
    }

    @Override
    public Map<Long, FornecedorTempera> fornecedores(Collection<Long> ids) {
        if (ids.isEmpty() || !cadastroDeFornecedoresExiste()) {
            return Map.of();
        }
        Map<Long, FornecedorTempera> mapa = new HashMap<>();
        jdbc.query("SELECT id, nome, whatsapp, whatsapp_cif FROM fornecedores WHERE id IN (" + marcas(ids.size()) + ")", rs -> {
            mapa.put(rs.getLong("id"), new FornecedorTempera(rs.getLong("id"), rs.getString("nome"),
                    formatar(cifrador.ler(rs.getString("whatsapp_cif"), rs.getString("whatsapp")))));
        }, new ArrayList<>(ids).toArray());
        return mapa;
    }

    private static String marcas(int n) {
        return String.join(",", Collections.nCopies(n, "?"));
    }
}
