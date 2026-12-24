package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class OperacaoSincronizadaRepositoryImpl implements IOperacaoSincronizadaRepository {

    private final CifradorCampo cifrador;
    private final RowMapper<OperacaoSincronizadaModel> mapper = this::mapear;

    private OperacaoSincronizadaModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        OperacaoSincronizadaModel o = new OperacaoSincronizadaModel();
        o.setId(rs.getLong("id"));
        o.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        o.setAtivo(rs.getBoolean("ativo"));
        o.setChave(rs.getObject("chave", UUID.class));
        o.setDispositivoId(rs.getObject("dispositivo_id", UUID.class));
        o.setTipo(TipoOperacao.valueOf(rs.getString("tipo")));
        o.setOrcamentoId(rs.getObject("orcamento_id", Long.class));
        o.setResultado(ResultadoOperacao.valueOf(rs.getString("resultado")));
        o.setMensagem(rs.getString("mensagem"));
        o.setEditadoEm(rs.getObject("editado_em", OffsetDateTime.class));
        o.setResposta(cifrador.ler(rs.getString("resposta_cif"), rs.getString("resposta")));
        return o;
    }

    private final JdbcTemplate jdbc;

    public OperacaoSincronizadaRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public void travarChave(UUID chave) {
        jdbc.queryForObject("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))::text", String.class, chave.toString());
    }

    @Override
    public Optional<OperacaoSincronizadaModel> buscarPorChave(UUID chave) {
        return jdbc.query("SELECT id, data_hora_criacao, ativo, chave, dispositivo_id, tipo, orcamento_id, resultado,"
                + " mensagem, editado_em, resposta::text AS resposta, resposta_cif FROM sincronizacao_operacoes WHERE chave = ?",
                mapper, chave).stream().findFirst();
    }

    @Override
    public void inserir(OperacaoSincronizadaModel o) {
        jdbc.update("INSERT INTO sincronizacao_operacoes (chave, dispositivo_id, tipo, orcamento_id, resultado,"
                + " mensagem, editado_em, resposta, resposta_cif) VALUES (?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?)", o.getChave(),
                o.getDispositivoId(), o.getTipo().name(), o.getOrcamentoId(), o.getResultado().name(), o.getMensagem(),
                o.getEditadoEm(), o.getResposta(), cifrador.cifrar(o.getResposta()));
    }

    /** Retenção das respostas guardadas (D12): a idempotência só importa na janela de reenvio. Devolve as linhas apagadas. */
    @Override
    public int apagarAnterioresA(OffsetDateTime limite) {
        return jdbc.update("DELETE FROM sincronizacao_operacoes WHERE data_hora_criacao < ?", limite);
    }

    @Override
    public List<Long> orcamentosSubstituidosPorOutroAparelho(OffsetDateTime desde, UUID dispositivoId, String mensagem) {
        return jdbc.queryForList("SELECT DISTINCT orcamento_id FROM sincronizacao_operacoes WHERE resultado ="
                + " 'APLICADA_COM_AVISO' AND mensagem = ? AND orcamento_id IS NOT NULL AND data_hora_criacao > ?"
                + " AND (?::uuid IS NULL OR dispositivo_id <> ?) ORDER BY orcamento_id", Long.class, mensagem, desde,
                dispositivoId, dispositivoId);
    }
}
