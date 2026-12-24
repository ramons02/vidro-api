package br.com.artevidros.business.projeto3d;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class Projeto3dRepositoryImpl implements IProjeto3dRepository {

    private static final RowMapper<Projeto3dLinkModel> LINK = (rs, n) -> {
        Projeto3dLinkModel m = new Projeto3dLinkModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setToken(rs.getString("token"));
        m.setUsuarioId(rs.getLong("usuario_id"));
        m.setRevogadoEm(rs.getObject("revogado_em", OffsetDateTime.class));
        return m;
    };

    private static final RowMapper<Projeto3dAmbienteModel> AMBIENTE = (rs, n) -> {
        Projeto3dAmbienteModel m = new Projeto3dAmbienteModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setCaminho(rs.getString("caminho"));
        m.setLarguraPx(rs.getInt("largura_px"));
        m.setAlturaPx(rs.getInt("altura_px"));
        m.setItemId(rs.getObject("item_id", Long.class));
        m.setItemAtivo(rs.getBoolean("item_ativo"));
        m.setPosX(rs.getBigDecimal("pos_x"));
        m.setPosY(rs.getBigDecimal("pos_y"));
        m.setLarguraRel(rs.getBigDecimal("largura_rel"));
        m.setRotacaoGraus(rs.getBigDecimal("rotacao_graus"));
        m.setGiroGraus(rs.getBigDecimal("giro_graus"));
        return m;
    };

    private final JdbcTemplate jdbc;

    public Projeto3dRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Projeto3dLinkModel> vigente(long orcamentoId) {
        return jdbc.query("SELECT * FROM projeto_3d_links WHERE orcamento_id = ? AND ativo", LINK, orcamentoId).stream()
                .findFirst();
    }

    @Override
    public boolean temHistorico(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM projeto_3d_links WHERE orcamento_id = ?)", Boolean.class, orcamentoId));
    }

    @Override
    public Projeto3dLinkModel inserir(long orcamentoId, String token, long usuarioId) {
        return jdbc.queryForObject("INSERT INTO projeto_3d_links (orcamento_id, token, usuario_id) VALUES (?, ?, ?) RETURNING *",
                LINK, orcamentoId, token, usuarioId);
    }

    @Override
    public int desativar(long orcamentoId) {
        return jdbc.update("UPDATE projeto_3d_links SET ativo = false, revogado_em = now() WHERE orcamento_id = ? AND ativo",
                orcamentoId);
    }

    @Override
    public Optional<Long> orcamentoDoTokenVigente(String token) {
        return jdbc.query("SELECT l.orcamento_id FROM projeto_3d_links l JOIN orcamentos o ON o.id = l.orcamento_id"
                + " WHERE l.token = ? AND l.ativo AND o.ativo", (rs, n) -> rs.getLong(1), token).stream().findFirst();
    }

    @Override
    public Optional<Projeto3dAmbienteModel> ambiente(long orcamentoId) {
        return jdbc.query("SELECT a.*, COALESCE(i.ativo, false) AS item_ativo FROM projeto_3d_ambientes a"
                + " LEFT JOIN orcamento_itens i ON i.id = a.item_id WHERE a.orcamento_id = ? AND a.ativo", AMBIENTE, orcamentoId)
                .stream().findFirst();
    }

    @Override
    public void gravarAmbiente(long orcamentoId, String caminho, int larguraPx, int alturaPx) {
        jdbc.update("INSERT INTO projeto_3d_ambientes (orcamento_id, caminho, largura_px, altura_px) VALUES (?, ?, ?, ?)"
                + " ON CONFLICT (orcamento_id) DO UPDATE SET caminho = EXCLUDED.caminho, largura_px = EXCLUDED.largura_px,"
                + " altura_px = EXCLUDED.altura_px, item_id = NULL, pos_x = NULL, pos_y = NULL, largura_rel = NULL,"
                + " rotacao_graus = NULL, giro_graus = NULL", orcamentoId, caminho, larguraPx, alturaPx);
    }

    @Override
    public void excluirAmbiente(long orcamentoId) {
        jdbc.update("DELETE FROM projeto_3d_ambientes WHERE orcamento_id = ?", orcamentoId);
    }

    @Override
    public void salvarPosicao(long orcamentoId, long itemId, BigDecimal x, BigDecimal y, BigDecimal largura, BigDecimal rotacao,
            BigDecimal giro) {
        jdbc.update("UPDATE projeto_3d_ambientes SET item_id = ?, pos_x = ?, pos_y = ?, largura_rel = ?, rotacao_graus = ?,"
                + " giro_graus = ? WHERE orcamento_id = ?", itemId, x, y, largura, rotacao, giro, orcamentoId);
    }

    @Override
    public boolean itemAtivoDoOrcamento(long orcamentoId, long itemId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM orcamento_itens WHERE id = ? AND orcamento_id = ? AND ativo)", Boolean.class, itemId,
                orcamentoId));
    }
}
