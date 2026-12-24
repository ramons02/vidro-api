package br.com.artevidros.business.privacidade;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class PrivacidadeRepositoryImpl implements IPrivacidadeRepository {
    static final String NOME_ANONIMIZADO = "Cadastro anonimizado";
    static final String TELEFONE_ANONIMIZADO = "0000000000";
    static final int PRAZO_DIAS = 15;

    private static final String FISCAL_CLIENTE = "EXISTS (SELECT 1 FROM orcamentos o WHERE o.cliente_id = ? AND o.status = 'APROVADO')"
            + " OR EXISTS (SELECT 1 FROM contratos x JOIN orcamentos o ON o.id = x.orcamento_id WHERE o.cliente_id = ?)"
            + " OR EXISTS (SELECT 1 FROM recibos x JOIN orcamentos o ON o.id = x.orcamento_id WHERE o.cliente_id = ?)"
            + " OR EXISTS (SELECT 1 FROM lancamentos_financeiros x JOIN orcamentos o ON o.id = x.orcamento_id"
            + " WHERE o.cliente_id = ?)";

    private final JdbcTemplate jdbc;
    private final CifradorCampo cifrador;

    public PrivacidadeRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public List<SolicitacaoDTO> listarSolicitacoes(LocalDate hoje) {
        return jdbc.query("SELECT id, tipo, titular_tipo, titular_id, recebida_em, atendida_em, resultado, reter_ate"
                + " FROM solicitacoes_titular ORDER BY (atendida_em IS NULL) DESC, recebida_em, id", (rs, n) -> {
                    LocalDate recebida = rs.getObject("recebida_em", LocalDate.class);
                    OffsetDateTime atendida = rs.getObject("atendida_em", OffsetDateTime.class);
                    Long dias = atendida == null ? PRAZO_DIAS - ChronoUnit.DAYS.between(recebida, hoje) : null;
                    return new SolicitacaoDTO(rs.getLong("id"), rs.getString("tipo"), rs.getString("titular_tipo"),
                            rs.getLong("titular_id"), recebida, atendida, rs.getString("resultado"),
                            rs.getObject("reter_ate", LocalDate.class), dias);
                });
    }

    @Override
    public long registrarSolicitacao(String tipo, String titularTipo, long titularId, LocalDate recebidaEm, long usuarioId) {
        return jdbc.queryForObject("INSERT INTO solicitacoes_titular (tipo, titular_tipo, titular_id, recebida_em, usuario_id)"
                + " VALUES (?, ?, ?, ?, ?) RETURNING id", Long.class, tipo, titularTipo, titularId, recebidaEm, usuarioId);
    }

    @Override
    public int atenderAbertas(String tipo, String titularTipo, long titularId, String resultado, LocalDate reterAte) {
        return jdbc.update("UPDATE solicitacoes_titular SET atendida_em = now(), resultado = ?, reter_ate = ? WHERE tipo = ?"
                + " AND titular_tipo = ? AND titular_id = ? AND atendida_em IS NULL", resultado, reterAte, tipo, titularTipo,
                titularId);
    }

    @Override
    public boolean clienteExiste(long id) {
        return existe("clientes", id);
    }

    @Override
    public boolean fornecedorExiste(long id) {
        return existe("fornecedores", id);
    }

    private boolean existe(String tabela, long id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM " + tabela + " WHERE id = ?)",
                Boolean.class, id));
    }

    @Override
    public List<Map<String, Object>> orcamentosDoCliente(long clienteId) {
        return jdbc.query("SELECT id, numero, status, valor_total, data_hora_criacao::date AS criado_em FROM orcamentos"
                + " WHERE cliente_id = ? ORDER BY numero", linha("id", "numero", "status", "valor_total", "criado_em"),
                clienteId);
    }

    @Override
    public List<Map<String, Object>> agendamentosDoCliente(long clienteId) {
        return jdbc.query("SELECT id, tipo, data, hora, situacao FROM agendamentos WHERE cliente_id = ? ORDER BY data, hora, id",
                linha("id", "tipo", "data", "hora", "situacao"), clienteId);
    }

    @Override
    public List<Map<String, Object>> contratosDoCliente(long clienteId) {
        return jdbc.query("SELECT x.id, x.orcamento_id, x.emitido_em, x.valor_total, x.ativo FROM contratos x JOIN orcamentos o"
                + " ON o.id = x.orcamento_id WHERE o.cliente_id = ? ORDER BY x.id",
                linha("id", "orcamento_id", "emitido_em", "valor_total", "ativo"), clienteId);
    }

    @Override
    public List<Map<String, Object>> recibosDoCliente(long clienteId) {
        return jdbc.query("SELECT x.id, x.numero, x.orcamento_id, x.valor, x.data_recebimento, x.ativo FROM recibos x JOIN"
                + " orcamentos o ON o.id = x.orcamento_id WHERE o.cliente_id = ? ORDER BY x.numero",
                linha("id", "numero", "orcamento_id", "valor", "data_recebimento", "ativo"), clienteId);
    }

    @Override
    public List<Map<String, Object>> lancamentosDoCliente(long clienteId) {
        return jdbc.query("SELECT x.id, x.orcamento_id, x.tipo, x.situacao, x.valor, x.data_lancamento, x.vencimento FROM"
                + " lancamentos_financeiros x JOIN orcamentos o ON o.id = x.orcamento_id WHERE o.cliente_id = ? ORDER BY x.id",
                linha("id", "orcamento_id", "tipo", "situacao", "valor", "data_lancamento", "vencimento"), clienteId);
    }

    @Override
    public List<Map<String, Object>> materiaisDoFornecedor(long fornecedorId) {
        return jdbc.query("SELECT id, nome, categoria, ativo FROM materiais WHERE fornecedor_id = ? ORDER BY id",
                linha("id", "nome", "categoria", "ativo"), fornecedorId);
    }

    @Override
    public long enviosTemperaDoFornecedor(long fornecedorId) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM envios_tempera WHERE fornecedor_id = ?", Long.class, fornecedorId);
        return n == null ? 0 : n;
    }

    @Override
    public Optional<LocalDate> ultimaEmissaoFiscalDoCliente(long clienteId) {
        return Optional.ofNullable(jdbc.queryForObject("SELECT max(d) FROM ("
                + " SELECT decidido_em::date AS d FROM orcamentos WHERE cliente_id = ? AND status = 'APROVADO'"
                + " UNION ALL SELECT x.emitido_em FROM contratos x JOIN orcamentos o ON o.id = x.orcamento_id WHERE o.cliente_id = ?"
                + " UNION ALL SELECT x.data_recebimento FROM recibos x JOIN orcamentos o ON o.id = x.orcamento_id WHERE o.cliente_id = ?"
                + " UNION ALL SELECT COALESCE(x.data_lancamento, x.vencimento) FROM lancamentos_financeiros x JOIN orcamentos o"
                + " ON o.id = x.orcamento_id WHERE o.cliente_id = ?) t", LocalDate.class, clienteId, clienteId, clienteId, clienteId));
    }

    @Override
    public boolean clienteTemVinculoFiscal(long clienteId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT " + FISCAL_CLIENTE, Boolean.class, clienteId, clienteId, clienteId,
                clienteId));
    }

    @Override
    public boolean clienteTemOutroVinculo(long clienteId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM orcamentos WHERE cliente_id = ?)"
                + " OR EXISTS (SELECT 1 FROM agendamentos WHERE cliente_id = ?)", Boolean.class, clienteId, clienteId));
    }

    @Override
    public boolean fornecedorTemVinculo(long fornecedorId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM materiais WHERE fornecedor_id = ?)"
                + " OR EXISTS (SELECT 1 FROM envios_tempera WHERE fornecedor_id = ?)", Boolean.class, fornecedorId,
                fornecedorId));
    }

    @Override
    public void apagarCliente(long id) {
        jdbc.update("DELETE FROM clientes WHERE id = ?", id);
    }

    @Override
    public void apagarFornecedor(long id) {
        jdbc.update("DELETE FROM fornecedor_categorias WHERE fornecedor_id = ?", id);
        jdbc.update("DELETE FROM fornecedores WHERE id = ?", id);
    }

    @Override
    public void anonimizarCliente(long id, boolean comDocumento) {
        jdbc.update("UPDATE clientes SET nome = ?, nome_busca = ?, nome_cif = ?, nome_idx = NULL, telefone = NULL,"
                + " telefone_cif = NULL, telefone_idx = NULL, email = NULL, email_cif = NULL, email_idx = NULL,"
                + " endereco = NULL, endereco_cif = NULL, numero = NULL, bairro = NULL, cep = NULL, ativo = false,"
                + " atualizado_em = now() WHERE id = ?", NOME_ANONIMIZADO, NOME_ANONIMIZADO.toLowerCase(),
                cifrador.cifrar(NOME_ANONIMIZADO), id);
        if (comDocumento) {
            jdbc.update("UPDATE clientes SET documento = NULL, documento_idx = NULL WHERE id = ?", id);
        }
    }

    @Override
    public void anonimizarFornecedor(long id, boolean comNome) {
        jdbc.update("UPDATE fornecedores SET telefone = ?, telefone_cif = ?, whatsapp = NULL, whatsapp_cif = NULL,"
                + " descricao = NULL, ativo = false WHERE id = ?", TELEFONE_ANONIMIZADO,
                cifrador.cifrar(TELEFONE_ANONIMIZADO), id);
        if (comNome) {
            jdbc.update("UPDATE fornecedores SET nome = ? WHERE id = ?", "Fornecedor anonimizado " + id, id);
        }
    }

    @Override
    public void anonimizarDocumentosDoCliente(long clienteId) {
        String nome = cifrador.cifrar(NOME_ANONIMIZADO);
        jdbc.update("UPDATE contratos SET contratante_nome = ?, contratante_nome_cif = ?, contratante_complemento = NULL,"
                + " contratante_complemento_cif = NULL WHERE orcamento_id IN (SELECT id FROM orcamentos WHERE cliente_id = ?)",
                NOME_ANONIMIZADO, nome, clienteId);
        jdbc.update("UPDATE recibos SET cliente_nome = ?, cliente_nome_cif = ? WHERE orcamento_id IN"
                + " (SELECT id FROM orcamentos WHERE cliente_id = ?)", NOME_ANONIMIZADO, nome, clienteId);
        byte[] marca = {0};
        jdbc.update("UPDATE assinaturas_proposta SET assinado_por = ?, assinado_por_cif = ?, ip = '0.0.0.0', ip_cif = ?,"
                + " aparelho = 'anonimizado', aparelho_cif = ?, imagem_png = ?, imagem_cif = ? WHERE orcamento_id IN"
                + " (SELECT id FROM orcamentos WHERE cliente_id = ?)", NOME_ANONIMIZADO, nome, cifrador.cifrar("0.0.0.0"),
                cifrador.cifrar("anonimizado"), marca, cifrador.cifrar(Base64.getEncoder().encodeToString(marca)), clienteId);
        jdbc.update("UPDATE clientes SET documento = NULL, documento_idx = NULL, atualizado_em = now() WHERE id = ?", clienteId);
    }

    @Override
    public List<long[]> retencoesVencidas(LocalDate hoje) {
        return jdbc.query("SELECT id, titular_id FROM solicitacoes_titular WHERE tipo = 'ELIMINACAO' AND titular_tipo = 'CLIENTE'"
                + " AND resultado = 'ANONIMIZADO' AND reter_ate IS NOT NULL AND reter_ate <= ? ORDER BY id",
                (rs, n) -> new long[] {rs.getLong("id"), rs.getLong("titular_id")}, hoje);
    }

    @Override
    public void concluirRetencao(long solicitacaoId) {
        jdbc.update("UPDATE solicitacoes_titular SET resultado = 'ELIMINADO' WHERE id = ?", solicitacaoId);
    }

    /** Monta um mapa com as colunas nomeadas em camelCase, a partir da posição no SELECT. */
    private static RowMapper<Map<String, Object>> linha(String... colunas) {
        return (ResultSet rs, int n) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String c : colunas) {
                m.put(camel(c), valor(rs, c));
            }
            return m;
        };
    }

    private static Object valor(ResultSet rs, String coluna) throws SQLException {
        Object v = rs.getObject(coluna);
        if (v instanceof java.sql.Date d) {
            return d.toLocalDate();
        }
        if (v instanceof java.sql.Time t) {
            return t.toLocalTime();
        }
        return v;
    }

    private static String camel(String coluna) {
        StringBuilder sb = new StringBuilder();
        boolean maiuscula = false;
        for (char c : coluna.toCharArray()) {
            if (c == '_') {
                maiuscula = true;
            } else {
                sb.append(maiuscula ? Character.toUpperCase(c) : c);
                maiuscula = false;
            }
        }
        return sb.toString();
    }
}
