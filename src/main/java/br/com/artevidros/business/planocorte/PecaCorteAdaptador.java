package br.com.artevidros.business.planocorte;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Adaptador de entrada do plano de corte (HU-17): lê a lista de corte gravada pela HU-12 (somente registros ativos de
 * itens ativos do orçamento) e a entrega como peças unitárias. A quantidade de cada linha de corte já é total, por
 * isso não é multiplicada de novo. Se o formato da HU-12 mudar, só esta classe muda.
 */
@Repository
public class PecaCorteAdaptador {
    private static final String SQL_PECAS = "SELECT oi.id AS item_id, c.peca, c.perfil, c.quantidade, c.medida_cm,"
            + " c.angulo_graus, ie.cor_nome"
            + " FROM orcamento_itens oi"
            + " JOIN orcamento_itens_esquadria ie ON ie.item_id = oi.id AND ie.ativo"
            + " JOIN orcamento_item_cortes c ON c.item_id = oi.id AND c.ativo"
            + " WHERE oi.orcamento_id = ? AND oi.ativo ORDER BY oi.posicao, oi.id, c.ordem, c.id";

    private static final String SQL_LINHAS = "SELECT ie.linha_nome, ie.trespasse_cm, ie.desconto_altura_cm"
            + " FROM orcamento_itens oi"
            + " JOIN orcamento_itens_esquadria ie ON ie.item_id = oi.id AND ie.ativo"
            + " WHERE oi.orcamento_id = ? AND oi.ativo ORDER BY oi.posicao, oi.id";

    /** Folgas de uma linha de alumínio como gravadas no item de esquadria. */
    public record LinhaUsada(String linha, BigDecimal trespasseCm, BigDecimal descontoAlturaCm) {}

    private final JdbcTemplate jdbc;

    public PecaCorteAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Peças unitárias na ordem do item e da peça; {@code ordem} é a posição nessa sequência. */
    public List<PecaCorte> pecas(long orcamentoId) {
        List<PecaCorte> pecas = new ArrayList<>();
        jdbc.query(SQL_PECAS, rs -> {
            int quantidade = rs.getInt("quantidade");
            for (int i = 0; i < quantidade; i++) {
                pecas.add(new PecaCorte(rs.getLong("item_id"), pecas.size(), rs.getString("peca"),
                        rs.getString("perfil"), PecaCorte.TipoPerfil.de(rs.getString("perfil")), rs.getString("cor_nome"),
                        rs.getBigDecimal("medida_cm"), angulo(rs.getInt("angulo_graus"))));
            }
        }, orcamentoId);
        return pecas;
    }

    /** Uma linha por item de esquadria ativo, na ordem dos itens (repetições são tratadas por quem usa). */
    public List<LinhaUsada> linhas(long orcamentoId) {
        return jdbc.query(SQL_LINHAS, (rs, n) -> new LinhaUsada(rs.getString("linha_nome"),
                rs.getBigDecimal("trespasse_cm"), rs.getBigDecimal("desconto_altura_cm")), orcamentoId);
    }

    static String angulo(int graus) {
        return graus + "° / " + graus + "°";
    }
}
