package br.com.artevidros.business.propostas;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class PropostaRepositoryImpl implements IPropostaRepository {

    private static final RowMapper<PropostaPdfModel> PDF = (rs, n) -> {
        PropostaPdfModel m = new PropostaPdfModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setVersao(rs.getInt("versao"));
        m.setCaminho(rs.getString("caminho"));
        m.setTamanhoBytes(rs.getLong("tamanho_bytes"));
        m.setHashSha256(rs.getString("hash_sha256").trim());
        m.setAssinada(rs.getBoolean("assinada"));
        m.setGeradoEm(rs.getObject("gerado_em", OffsetDateTime.class));
        return m;
    };

    private static final RowMapper<PropostaLinkModel> LINK = (rs, n) -> {
        PropostaLinkModel m = new PropostaLinkModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        m.setToken(rs.getString("token").trim());
        m.setExpiraEm(rs.getObject("expira_em", OffsetDateTime.class));
        m.setRevogadoEm(rs.getObject("revogado_em", OffsetDateTime.class));
        return m;
    };

    private final JdbcTemplate jdbc;

    public PropostaRepositoryImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<PropostaPdfModel> ultimoPdf(long orcamentoId) {
        return jdbc.query("SELECT * FROM propostas_pdf WHERE orcamento_id = ? AND ativo ORDER BY versao DESC LIMIT 1", PDF,
                orcamentoId).stream().findFirst();
    }

    @Override
    public Optional<PropostaPdfModel> ultimoPdfSemAssinatura(long orcamentoId) {
        return jdbc.query("SELECT * FROM propostas_pdf WHERE orcamento_id = ? AND ativo AND NOT assinada"
                + " ORDER BY versao DESC LIMIT 1", PDF, orcamentoId).stream().findFirst();
    }

    @Override
    public void inserirPdf(PropostaPdfModel pdf) {
        jdbc.update("INSERT INTO propostas_pdf (orcamento_id, versao, caminho, tamanho_bytes, hash_sha256, assinada)"
                + " VALUES (?, ?, ?, ?, ?, ?)", pdf.getOrcamentoId(), pdf.getVersao(), pdf.getCaminho(),
                pdf.getTamanhoBytes(), pdf.getHashSha256(), pdf.isAssinada());
    }

    @Override
    public void atualizarPdf(long id, long tamanhoBytes, String hashSha256) {
        jdbc.update("UPDATE propostas_pdf SET tamanho_bytes = ?, hash_sha256 = ?, gerado_em = now() WHERE id = ?",
                tamanhoBytes, hashSha256, id);
    }

    @Override
    public Optional<PropostaLinkModel> linkDoOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM proposta_links WHERE orcamento_id = ?", LINK, orcamentoId).stream().findFirst();
    }

    @Override
    public void inserirLink(long orcamentoId, String token, OffsetDateTime expiraEm) {
        jdbc.update("INSERT INTO proposta_links (orcamento_id, token, expira_em) VALUES (?, ?, ?)", orcamentoId, token,
                expiraEm);
    }

    @Override
    public Optional<PropostaLinkModel> linkValido(String token) {
        return jdbc.query("SELECT * FROM proposta_links WHERE token = ? AND ativo AND revogado_em IS NULL"
                + " AND expira_em > now()", LINK, token).stream().findFirst();
    }
}
