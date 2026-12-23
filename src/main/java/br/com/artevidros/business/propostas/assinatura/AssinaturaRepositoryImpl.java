package br.com.artevidros.business.propostas.assinatura;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AssinaturaRepositoryImpl implements IAssinaturaRepository {

    private static final RowMapper<AssinaturaModel> MAPA = (rs, n) -> {
        AssinaturaModel m = new AssinaturaModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setImagemPng(rs.getBytes("imagem_png"));
        m.setImagemSha256(rs.getString("imagem_sha256").trim());
        m.setDocumentoHash(rs.getString("documento_hash").trim());
        m.setAssinadoEm(rs.getObject("assinado_em", OffsetDateTime.class));
        m.setAssinadoPor(rs.getString("assinado_por"));
        m.setIp(rs.getString("ip"));
        m.setAparelho(rs.getString("aparelho"));
        m.setCodigoVerificacao(rs.getString("codigo_verificacao").trim());
        return m;
    };

    private final JdbcTemplate jdbc;

    public AssinaturaRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<AssinaturaModel> doOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM assinaturas_proposta WHERE orcamento_id = ?", MAPA, orcamentoId).stream().findFirst();
    }

    @Override
    public boolean existePara(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM assinaturas_proposta WHERE orcamento_id = ?)", Boolean.class, orcamentoId));
    }

    @Override
    public void inserir(AssinaturaModel a) {
        jdbc.update("INSERT INTO assinaturas_proposta (orcamento_id, imagem_png, imagem_sha256, documento_hash, assinado_em,"
                + " assinado_por, ip, aparelho, codigo_verificacao) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", a.getOrcamentoId(),
                a.getImagemPng(), a.getImagemSha256(), a.getDocumentoHash(), a.getAssinadoEm(), a.getAssinadoPor(), a.getIp(),
                a.getAparelho(), a.getCodigoVerificacao());
    }
}
