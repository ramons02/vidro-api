package br.com.artevidros.business.guiaobra;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class GuiaEtapaRepositoryImpl implements IGuiaEtapaRepository {

    private static final RowMapper<GuiaEtapaModel> MAPPER = (rs, n) -> {
        GuiaEtapaModel e = new GuiaEtapaModel();
        e.setId(rs.getLong("id"));
        e.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        e.setAtivo(rs.getBoolean("ativo"));
        e.setOrcamentoId(rs.getLong("orcamento_id"));
        e.setLista(ListaGuia.valueOf(rs.getString("lista")));
        e.setOrdem(rs.getInt("ordem"));
        e.setDescricao(rs.getString("descricao"));
        e.setConcluida(rs.getBoolean("concluida"));
        e.setConcluidaEm(rs.getObject("concluida_em", OffsetDateTime.class));
        return e;
    };

    private final JdbcTemplate jdbc;

    public GuiaEtapaRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<GuiaEtapaModel> doOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM guia_etapas WHERE orcamento_id = ? AND ativo ORDER BY lista DESC, ordem",
                MAPPER, orcamentoId);
    }

    @Override
    public void criarSeAusentes(long orcamentoId, ListaGuia lista, List<String> descricoes) {
        for (int i = 0; i < descricoes.size(); i++) {
            jdbc.update("INSERT INTO guia_etapas (orcamento_id, lista, ordem, descricao) VALUES (?, ?, ?, ?)"
                    + " ON CONFLICT (orcamento_id, lista, ordem) DO NOTHING", orcamentoId, lista.name(), i + 1,
                    descricoes.get(i));
        }
    }

    @Override
    public Optional<GuiaEtapaModel> buscar(long orcamentoId, long etapaId) {
        return jdbc.query("SELECT * FROM guia_etapas WHERE id = ? AND orcamento_id = ? AND ativo", MAPPER, etapaId, orcamentoId)
                .stream().findFirst();
    }

    @Override
    public void atualizarConclusao(long etapaId, boolean concluida, OffsetDateTime concluidaEm) {
        jdbc.update("UPDATE guia_etapas SET concluida = ?, concluida_em = ? WHERE id = ?", concluida, concluidaEm, etapaId);
    }
}
