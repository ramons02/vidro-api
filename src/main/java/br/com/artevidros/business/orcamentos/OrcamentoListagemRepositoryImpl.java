package br.com.artevidros.business.orcamentos;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import br.com.artevidros.business.clientes.NormalizacaoCliente;
import br.com.artevidros.core.seguranca.CifradorCampo;
import org.springframework.stereotype.Repository;

@Repository
public class OrcamentoListagemRepositoryImpl implements IOrcamentoListagemRepository {

    private static final String SELECT = "SELECT o.id, o.id_local, o.numero, c.nome AS cliente_nome, c.nome_cif AS cliente_nome_cif, o.descricao, o.descricao_cif,"
            + " o.valor_total, o.status, o.enviado_em, o.decidido_em, o.atualizado_em,"
            + " EXISTS (SELECT 1 FROM assinaturas_proposta a WHERE a.orcamento_id = o.id) AS assinado"
            + " FROM orcamentos o JOIN clientes c ON c.id = o.cliente_id";

    private final RowMapper<OrcamentoResumoModel> mapper = (rs, n) -> new OrcamentoResumoModel(rs.getLong("id"),
            rs.getObject("id_local", UUID.class), rs.getInt("numero"),
            this.cifrador.ler(rs.getString("cliente_nome_cif"), rs.getString("cliente_nome")),
            this.cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")), rs.getBigDecimal("valor_total"),
            StatusOrcamento.valueOf(rs.getString("status")),
            rs.getObject("enviado_em", OffsetDateTime.class), rs.getObject("decidido_em", OffsetDateTime.class),
            rs.getBoolean("assinado"), rs.getObject("atualizado_em", OffsetDateTime.class));

    private final JdbcTemplate jdbc;
    private CifradorCampo cifrador;

    public OrcamentoListagemRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public List<OrcamentoResumoModel> listar(StatusOrcamento status, String termoNome, Integer numero, int tamanho,
            int deslocamento) {
        List<Object> args = new ArrayList<>();
        String where = filtro(status, termoNome, numero, args);
        args.add(tamanho);
        args.add(deslocamento);
        return jdbc.query(SELECT + where + " ORDER BY o.numero DESC LIMIT ? OFFSET ?", mapper, args.toArray());
    }

    @Override
    public long contar(StatusOrcamento status, String termoNome, Integer numero) {
        List<Object> args = new ArrayList<>();
        String where = filtro(status, termoNome, numero, args);
        Long total = jdbc.queryForObject("SELECT count(*) FROM orcamentos o JOIN clientes c ON c.id = o.cliente_id" + where,
                Long.class, args.toArray());
        return total == null ? 0 : total;
    }

    @Override
    public Optional<OrcamentoResumoModel> buscarResumo(long id) {
        return jdbc.query(SELECT + " WHERE o.id = ?", mapper, id).stream().findFirst();
    }

    /** Monta a cláusula WHERE só com marcadores; os valores entram em {@code args}. */
    private String filtro(StatusOrcamento status, String termoNome, Integer numero, List<Object> args) {
        StringBuilder sql = new StringBuilder(" WHERE o.ativo");
        if (status != null) {
            sql.append(" AND o.status = ?");
            args.add(status.name());
        }
        boolean porNome = termoNome != null && !termoNome.isEmpty();
        if (porNome || numero != null) {
            sql.append(" AND (");
            if (porNome) {
                // o nome do cliente está cifrado: acha-se os clientes pelo valor decifrado, na API (D4)
                sql.append("c.id = ANY (?)");
                args.add(idsDeClientesPorNome(termoNome));
            }
            if (numero != null) {
                sql.append(porNome ? " OR " : "").append("o.numero = ?");
                args.add(numero);
            }
            sql.append(")");
        }
        return sql.toString();
    }

    private Long[] idsDeClientesPorNome(String termoNome) {
        List<Long> ids = new ArrayList<>();
        jdbc.query("SELECT id, nome, nome_cif FROM clientes", rs -> {
            String nome = cifrador.ler(rs.getString("nome_cif"), rs.getString("nome"));
            if (NormalizacaoCliente.paraBusca(nome).contains(termoNome)) {
                ids.add(rs.getLong("id"));
            }
        });
        return ids.toArray(new Long[0]);
    }
}
