package br.com.artevidros.business.inicio;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ResumoOrcamentosQuery implements IResumoOrcamentosQuery {
    private final JdbcTemplate jdbc;
    private final CifradorCampo cifrador;

    public ResumoOrcamentosQuery(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public BigDecimal aprovadoNoPeriodo(OffsetDateTime inicio, OffsetDateTime fim) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(valor_total), 0) FROM orcamentos WHERE ativo AND status = 'APROVADO'"
                + " AND decidido_em >= ? AND decidido_em < ?", BigDecimal.class, inicio, fim);
    }

    @Override
    public int contarAbertos() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM orcamentos WHERE ativo AND status IN ('RASCUNHO', 'ENVIADO')",
                Integer.class);
    }

    @Override
    public int contarObrasEmAndamento() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM orcamentos o WHERE o.ativo AND o.status = 'APROVADO'"
                + " AND NOT EXISTS (SELECT 1 FROM entregas_obra e WHERE e.orcamento_id = o.id)", Integer.class);
    }

    @Override
    public List<OrcamentoResumoDTO> ultimos(int limite) {
        return jdbc.query("SELECT o.id, o.numero, c.nome AS cliente_nome, c.nome_cif AS cliente_nome_cif, o.descricao, o.descricao_cif, o.status, o.valor_total"
                + " FROM orcamentos o JOIN clientes c ON c.id = o.cliente_id WHERE o.ativo"
                + " ORDER BY o.atualizado_em DESC, o.numero DESC LIMIT ?",
                (rs, n) -> new OrcamentoResumoDTO(rs.getLong("id"), String.format("#%04d", rs.getInt("numero")),
                        cifrador.ler(rs.getString("cliente_nome_cif"), rs.getString("cliente_nome")),
                        cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")), rs.getString("status"),
                        rs.getBigDecimal("valor_total").setScale(2, java.math.RoundingMode.HALF_UP)),
                limite);
    }
}
