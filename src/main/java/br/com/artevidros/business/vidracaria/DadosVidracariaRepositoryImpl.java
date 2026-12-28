package br.com.artevidros.business.vidracaria;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class DadosVidracariaRepositoryImpl implements IDadosVidracariaRepository {
    private final JdbcTemplate jdbc;
    private final CifradorCampo cifrador;
    private final RowMapper<DadosVidracariaModel> mapper = this::mapear;

    private DadosVidracariaModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        DadosVidracariaModel d = new DadosVidracariaModel();
        d.setId(rs.getLong("id"));
        d.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        d.setAtivo(rs.getBoolean("ativo"));
        d.setNome(rs.getString("nome"));
        d.setCnpj(cifrador.decifrar(rs.getString("cnpj")));
        d.setLogradouro(cifrador.decifrar(rs.getString("logradouro")));
        d.setNumero(cifrador.decifrar(rs.getString("numero")));
        d.setBairro(cifrador.decifrar(rs.getString("bairro")));
        d.setCidade(rs.getString("cidade"));
        d.setUf(rs.getString("uf"));
        d.setCep(cifrador.decifrar(rs.getString("cep")));
        d.setTelefone(cifrador.decifrar(rs.getString("telefone")));
        d.setEmail(cifrador.decifrar(rs.getString("email")));
        d.setContatoPrivacidade(cifrador.decifrar(rs.getString("contato_privacidade")));
        d.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        return d;
    }

    public DadosVidracariaRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public Optional<DadosVidracariaModel> buscar() {
        return jdbc.query("SELECT * FROM dados_vidracaria WHERE unico = true", mapper).stream().findFirst();
    }

    @Override
    public void salvar(DadosVidracariaModel d) {
        jdbc.update("INSERT INTO dados_vidracaria (nome, cnpj, logradouro, numero, bairro, cidade, uf, cep, telefone, email,"
                + " contato_privacidade) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (unico) DO UPDATE SET nome = EXCLUDED.nome,"
                + " cnpj = EXCLUDED.cnpj, logradouro = EXCLUDED.logradouro, numero = EXCLUDED.numero,"
                + " bairro = EXCLUDED.bairro, cidade = EXCLUDED.cidade, uf = EXCLUDED.uf, cep = EXCLUDED.cep,"
                + " telefone = EXCLUDED.telefone, email = EXCLUDED.email,"
                + " contato_privacidade = EXCLUDED.contato_privacidade, atualizado_em = now()",
                d.getNome(), cifrador.cifrar(d.getCnpj()), cifrador.cifrar(d.getLogradouro()),
                cifrador.cifrar(d.getNumero()), cifrador.cifrar(d.getBairro()), d.getCidade(), d.getUf(),
                cifrador.cifrar(d.getCep()), cifrador.cifrar(d.getTelefone()), cifrador.cifrar(d.getEmail()),
                cifrador.cifrar(d.getContatoPrivacidade()));
    }
}
