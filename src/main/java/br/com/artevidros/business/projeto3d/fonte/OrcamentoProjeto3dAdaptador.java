package br.com.artevidros.business.projeto3d.fonte;

import br.com.artevidros.business.projeto3d.dto.ItemProjeto3dDTO;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class OrcamentoProjeto3dAdaptador implements OrcamentoProjeto3dConsulta {
    private final JdbcTemplate jdbc;

    public OrcamentoProjeto3dAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ItemProjeto3dDTO> itens(long orcamentoId) {
        return jdbc.query("SELECT i.vidro_nome, i.largura_cm, i.altura_cm, i.quantidade, e.tipologia_nome, e.num_folhas,"
                + " e.cor_nome, t.modelo, t.categoria FROM orcamento_itens i LEFT JOIN orcamento_itens_esquadria e ON e.item_id = i.id"
                + " AND e.ativo LEFT JOIN tipologias t ON t.id = e.tipologia_id"
                + " WHERE i.orcamento_id = ? AND i.ativo ORDER BY i.posicao, i.id", (rs, n) -> {
                    String tipologia = rs.getString("tipologia_nome");
                    String vidro = rs.getString("vidro_nome");
                    if (tipologia == null) {
                        return new ItemProjeto3dDTO("VIDRO", "Vidro " + vidro, null, null, vidro, rs.getBigDecimal("largura_cm"),
                                rs.getBigDecimal("altura_cm"), rs.getInt("quantidade"), null, null);
                    }
                    return new ItemProjeto3dDTO("ESQUADRIA", tipologia, rs.getInt("num_folhas"), rs.getString("cor_nome"), vidro,
                            rs.getBigDecimal("largura_cm"), rs.getBigDecimal("altura_cm"), rs.getInt("quantidade"), rs.getString("modelo"), rs.getString("categoria"));
                }, orcamentoId);
    }

    @Override
    public List<Long> idsDosItens(long orcamentoId) {
        return jdbc.query("SELECT id FROM orcamento_itens WHERE orcamento_id = ? AND ativo ORDER BY posicao, id",
                (rs, n) -> rs.getLong(1), orcamentoId);
    }
}
