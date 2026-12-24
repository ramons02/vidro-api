package br.com.artevidros.business.propostas.assinatura;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class AssinaturaRepositoryImpl implements IAssinaturaRepository {

    private final CifradorCampo cifrador;
    private final RowMapper<AssinaturaModel> mapa = this::mapear;

    private AssinaturaModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        AssinaturaModel m = new AssinaturaModel();
        m.setId(rs.getLong("id"));
        m.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        m.setAtivo(rs.getBoolean("ativo"));
        m.setOrcamentoId(rs.getLong("orcamento_id"));
        String imagem = rs.getString("imagem_cif");
        m.setImagemPng(imagem != null ? Base64.getDecoder().decode(cifrador.decifrar(imagem)) : rs.getBytes("imagem_png"));
        m.setImagemSha256(rs.getString("imagem_sha256").trim());
        m.setDocumentoHash(rs.getString("documento_hash").trim());
        m.setAssinadoEm(rs.getObject("assinado_em", OffsetDateTime.class));
        m.setAssinadoPor(cifrador.ler(rs.getString("assinado_por_cif"), rs.getString("assinado_por")));
        m.setIp(cifrador.ler(rs.getString("ip_cif"), rs.getString("ip")));
        m.setAparelho(cifrador.ler(rs.getString("aparelho_cif"), rs.getString("aparelho")));
        m.setCodigoVerificacao(rs.getString("codigo_verificacao").trim());
        return m;
    }

    private final JdbcTemplate jdbc;

    public AssinaturaRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public Optional<AssinaturaModel> doOrcamento(long orcamentoId) {
        return jdbc.query("SELECT * FROM assinaturas_proposta WHERE orcamento_id = ?", mapa, orcamentoId).stream().findFirst();
    }

    @Override
    public boolean existePara(long orcamentoId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM assinaturas_proposta WHERE orcamento_id = ?)", Boolean.class, orcamentoId));
    }

    @Override
    public void inserir(AssinaturaModel a) {
        jdbc.update("INSERT INTO assinaturas_proposta (orcamento_id, imagem_png, imagem_sha256, documento_hash, assinado_em,"
                + " assinado_por, ip, aparelho, codigo_verificacao, assinado_por_cif, ip_cif, aparelho_cif, imagem_cif)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", a.getOrcamentoId(),
                a.getImagemPng(), a.getImagemSha256(), a.getDocumentoHash(), a.getAssinadoEm(), a.getAssinadoPor(), a.getIp(),
                a.getAparelho(), a.getCodigoVerificacao(), cifrador.cifrar(a.getAssinadoPor()), cifrador.cifrar(a.getIp()),
                cifrador.cifrar(a.getAparelho()), cifrador.cifrar(Base64.getEncoder().encodeToString(a.getImagemPng())));
    }
}
