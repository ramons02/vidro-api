package br.com.artevidros.business.clientes;

import br.com.artevidros.core.repositories.AbstractRepository;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class ClienteRepositoryImpl extends AbstractRepository<ClienteModel> implements IClienteRepository {

    static final String CONTEXTO_DOCUMENTO = "cliente.documento";
    static final String CONTEXTO_NOME = "cliente.nome";
    static final String CONTEXTO_TELEFONE = "cliente.telefone";
    static final String CONTEXTO_EMAIL = "cliente.email";

    private final CifradorCampo cifrador;
    private final RowMapper<ClienteModel> mapper = this::mapear;

    private ClienteModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        ClienteModel c = new ClienteModel();
        c.setId(rs.getLong("id"));
        c.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        c.setAtivo(rs.getBoolean("ativo"));
        c.setNome(cifrador.ler(rs.getString("nome_cif"), rs.getString("nome")));
        c.setNomeBusca(NormalizacaoCliente.paraBusca(c.getNome()));
        c.setTelefone(cifrador.ler(rs.getString("telefone_cif"), rs.getString("telefone")));
        c.setEmail(cifrador.ler(rs.getString("email_cif"), rs.getString("email")));
        c.setEndereco(cifrador.ler(rs.getString("endereco_cif"), rs.getString("endereco")));
        c.setCidade(rs.getString("cidade"));
        c.setDocumento(cifrador.decifrar(rs.getString("documento")));
        c.setNumero(cifrador.decifrar(rs.getString("numero")));
        c.setBairro(cifrador.decifrar(rs.getString("bairro")));
        c.setUf(rs.getString("uf"));
        c.setCep(cifrador.decifrar(rs.getString("cep")));
        c.setIdLocal(rs.getObject("id_local", UUID.class));
        c.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        return c;
    }

    public ClienteRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        super(jdbc);
        this.cifrador = cifrador;
    }

    @Override
    protected String getTableName() {
        return "clientes";
    }

    @Override
    protected RowMapper<ClienteModel> getRowMapper() {
        return mapper;
    }

    @Override
    public List<ClienteModel> listarTodos() {
        return ordenar(jdbc.query(getSelectSql() + " WHERE ativo = true", mapper));
    }

    @Override
    public List<ClienteModel> listarTodosIncluindoInativos() {
        return ordenar(jdbc.query(getSelectSql(), mapper));
    }

    /**
     * Nome parcial sobre o valor decifrado (a cifra impede LIKE no banco, D4) e igualdade exata de telefone, e-mail e
     * documento pelos índices cegos (atual e anterior). Sem filtro nenhum, lista todos.
     */
    @Override
    public List<ClienteModel> buscar(String termoNome, List<String> indicesTelefone, List<String> indicesEmail,
            List<String> indicesDocumento, boolean incluirDesativados) {
        String ativo = incluirDesativados ? "true" : "ativo = true";
        boolean semFiltro = (termoNome == null || termoNome.isEmpty()) && indicesTelefone.isEmpty()
                && indicesEmail.isEmpty() && indicesDocumento.isEmpty();
        if (semFiltro) {
            return ordenar(jdbc.query(getSelectSql() + " WHERE " + ativo, mapper));
        }
        Set<Long> ids = new LinkedHashSet<>();
        if (termoNome != null && !termoNome.isEmpty()) {
            jdbc.query("SELECT id, nome, nome_cif FROM clientes WHERE " + ativo, rs -> {
                String nome = cifrador.ler(rs.getString("nome_cif"), rs.getString("nome"));
                if (NormalizacaoCliente.paraBusca(nome).contains(termoNome)) {
                    ids.add(rs.getLong("id"));
                }
            });
        }
        List<Object> args = new ArrayList<>();
        List<String> condicoes = new ArrayList<>();
        incluir(condicoes, args, "telefone_idx", indicesTelefone);
        incluir(condicoes, args, "email_idx", indicesEmail);
        incluir(condicoes, args, "documento_idx", indicesDocumento);
        if (!condicoes.isEmpty()) {
            ids.addAll(jdbc.queryForList("SELECT id FROM clientes WHERE " + ativo + " AND (" + String.join(" OR ", condicoes)
                    + ")", Long.class, args.toArray()));
        }
        if (ids.isEmpty()) {
            return List.of();
        }
        return ordenar(jdbc.query(getSelectSql() + " WHERE id = ANY (?)", mapper, (Object) ids.toArray(new Long[0])));
    }

    private static void incluir(List<String> condicoes, List<Object> args, String coluna, List<String> indices) {
        if (indices.isEmpty()) {
            return;
        }
        condicoes.add(coluna + " IN (" + String.join(", ", java.util.Collections.nCopies(indices.size(), "?")) + ")");
        args.addAll(indices);
    }

    private static List<ClienteModel> ordenar(List<ClienteModel> lista) {
        return lista.stream().sorted(Comparator.comparing(ClienteModel::getNomeBusca).thenComparing(ClienteModel::getId))
                .toList();
    }

    @Override
    public Optional<ClienteModel> buscarPorIdLocal(UUID idLocal) {
        return jdbc.query(getSelectSql() + " WHERE id_local = ?", mapper, idLocal).stream().findFirst();
    }

    /** Transição (HU-32): grava o claro e o cifrado juntos até a contração; o cifrado é a fonte de leitura. */
    @Override
    public ClienteModel salvar(ClienteModel c) {
        Long id = jdbc.queryForObject(
                "INSERT INTO clientes (nome, nome_busca, telefone, email, endereco, cidade, id_local, ativo,"
                        + " documento, documento_idx, numero, bairro, uf, cep,"
                        + " nome_cif, nome_idx, telefone_cif, telefone_idx, email_cif, email_idx, endereco_cif)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                Long.class, c.getNome(), NormalizacaoCliente.paraBusca(c.getNome()), c.getTelefone(), c.getEmail(),
                c.getEndereco(), c.getCidade(), c.getIdLocal(), c.isAtivo(), cifrador.cifrar(c.getDocumento()),
                indiceDocumento(c), cifrador.cifrar(c.getNumero()), cifrador.cifrar(c.getBairro()), c.getUf(),
                cifrador.cifrar(c.getCep()), cifrador.cifrar(c.getNome()), indiceNome(c), cifrador.cifrar(c.getTelefone()),
                cifrador.indice(CONTEXTO_TELEFONE, c.getTelefone()), cifrador.cifrar(c.getEmail()),
                cifrador.indice(CONTEXTO_EMAIL, c.getEmail()), cifrador.cifrar(c.getEndereco()));
        c.setId(id);
        return c;
    }

    @Override
    public void atualizar(ClienteModel c) {
        jdbc.update("UPDATE clientes SET nome = ?, nome_busca = ?, telefone = ?, email = ?, endereco = ?, cidade = ?,"
                + " documento = ?, documento_idx = ?, numero = ?, bairro = ?, uf = ?, cep = ?,"
                + " nome_cif = ?, nome_idx = ?, telefone_cif = ?, telefone_idx = ?, email_cif = ?, email_idx = ?,"
                + " endereco_cif = ?, atualizado_em = now() WHERE id = ?", c.getNome(),
                NormalizacaoCliente.paraBusca(c.getNome()), c.getTelefone(), c.getEmail(), c.getEndereco(), c.getCidade(),
                cifrador.cifrar(c.getDocumento()), indiceDocumento(c), cifrador.cifrar(c.getNumero()),
                cifrador.cifrar(c.getBairro()), c.getUf(), cifrador.cifrar(c.getCep()), cifrador.cifrar(c.getNome()),
                indiceNome(c), cifrador.cifrar(c.getTelefone()), cifrador.indice(CONTEXTO_TELEFONE, c.getTelefone()),
                cifrador.cifrar(c.getEmail()), cifrador.indice(CONTEXTO_EMAIL, c.getEmail()),
                cifrador.cifrar(c.getEndereco()), c.getId());
    }

    @Override
    public int contarDocumentosEmitidos(Long clienteId) {
        Integer total = jdbc.queryForObject("SELECT (SELECT count(*) FROM contratos x JOIN orcamentos o ON o.id = x.orcamento_id"
                + " WHERE o.cliente_id = ?) + (SELECT count(*) FROM recibos x JOIN orcamentos o ON o.id = x.orcamento_id"
                + " WHERE o.cliente_id = ?) + (SELECT count(*) FROM assinaturas_proposta x JOIN orcamentos o"
                + " ON o.id = x.orcamento_id WHERE o.cliente_id = ?)", Integer.class, clienteId, clienteId, clienteId);
        return total == null ? 0 : total;
    }

    @Override
    public void definirAtivo(Long id, boolean ativo) {
        jdbc.update("UPDATE clientes SET ativo = ?, atualizado_em = now() WHERE id = ?", ativo, id);
    }

    @Override
    public void apagar(Long id) {
        jdbc.update("DELETE FROM clientes WHERE id = ?", id);
    }

    private String indiceNome(ClienteModel c) {
        return cifrador.indice(CONTEXTO_NOME, NormalizacaoCliente.paraBusca(c.getNome()));
    }

    private String indiceDocumento(ClienteModel c) {
        return cifrador.indice(CONTEXTO_DOCUMENTO, c.getDocumento());
    }
}
