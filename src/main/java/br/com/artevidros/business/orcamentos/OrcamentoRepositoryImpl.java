package br.com.artevidros.business.orcamentos;

import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.clientes.TipoHistorico;
import br.com.artevidros.core.seguranca.CifradorCampo;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class OrcamentoRepositoryImpl implements IOrcamentoRepository {

    private static final String SELECT = "SELECT o.*, c.nome_cif AS cliente_nome_cif FROM orcamentos o"
            + " JOIN clientes c ON c.id = o.cliente_id";

    private final CifradorCampo cifrador;
    private final RowMapper<OrcamentoModel> mapper = this::mapear;

    private OrcamentoModel mapear(java.sql.ResultSet rs, int n) throws java.sql.SQLException {
        OrcamentoModel o = new OrcamentoModel();
        o.setId(rs.getLong("id"));
        o.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        o.setAtivo(rs.getBoolean("ativo"));
        o.setIdLocal(rs.getObject("id_local", UUID.class));
        o.setNumero(rs.getInt("numero"));
        o.setClienteId(rs.getLong("cliente_id"));
        o.setClienteNome(cifrador.decifrar(rs.getString("cliente_nome_cif")));
        o.setDescricao(cifrador.decifrar(rs.getString("descricao_cif")));
        o.setStatus(StatusOrcamento.valueOf(rs.getString("status")));
        o.setPercentualInstalacao(rs.getObject("percentual_instalacao", BigDecimal.class));
        o.setValidadeDias(rs.getInt("validade_dias"));
        o.setAreaTotalM2(rs.getObject("area_total_m2", BigDecimal.class));
        o.setValorItens(rs.getObject("valor_itens", BigDecimal.class));
        o.setValorInstalacao(rs.getObject("valor_instalacao", BigDecimal.class));
        o.setValorTotal(rs.getObject("valor_total", BigDecimal.class));
        o.setDesconto(rs.getObject("desconto", BigDecimal.class));
        o.setFormaPagamento(FormaPagamento.ler(rs.getString("forma_pagamento")));
        o.setDataConclusao(rs.getObject("data_conclusao", java.time.LocalDate.class));
        o.setSolicitarNf(rs.getBoolean("solicitar_nf"));
        o.setVersao(rs.getInt("versao"));
        o.setAtualizadoEm(rs.getObject("atualizado_em", OffsetDateTime.class));
        o.setEditadoEm(rs.getObject("editado_em", OffsetDateTime.class));
        o.setCongeladoEm(rs.getObject("congelado_em", OffsetDateTime.class));
        o.setEnviadoEm(rs.getObject("enviado_em", OffsetDateTime.class));
        o.setValidoAte(rs.getObject("valido_ate", java.time.LocalDate.class));
        o.setDecididoEm(rs.getObject("decidido_em", OffsetDateTime.class));
        o.setDecididoPor(rs.getObject("decidido_por", Long.class));
        return o;
    }

    private static final RowMapper<OrcamentoItemModel> ITEM_MAPPER = (rs, n) -> {
        OrcamentoItemModel i = new OrcamentoItemModel();
        i.setId(rs.getLong("id"));
        i.setDataHoraCriacao(rs.getObject("data_hora_criacao", OffsetDateTime.class));
        i.setAtivo(rs.getBoolean("ativo"));
        i.setOrcamentoId(rs.getLong("orcamento_id"));
        i.setPosicao(rs.getInt("posicao"));
        i.setTipo(TipoItemOrcamento.valueOf(rs.getString("tipo")));
        i.setMaterialId(rs.getLong("material_id"));
        i.setVidroNome(rs.getString("vidro_nome"));
        i.setVidroPrecoM2(rs.getObject("vidro_preco_m2", BigDecimal.class));
        i.setLarguraCm(rs.getObject("largura_cm", BigDecimal.class));
        i.setAlturaCm(rs.getObject("altura_cm", BigDecimal.class));
        i.setQuantidade(rs.getInt("quantidade"));
        i.setAreaM2(rs.getObject("area_m2", BigDecimal.class));
        i.setValorVidro(rs.getObject("valor_vidro", BigDecimal.class));
        i.setValorItem(rs.getObject("valor_item", BigDecimal.class));
        i.setProduto(rs.getString("produto"));
        i.setModeloPeca(rs.getString("modelo_peca"));
        i.setNumFolhas(rs.getObject("num_folhas", Integer.class));
        i.setCorFerragem(rs.getString("cor_ferragem"));
        return i;
    };

    private final JdbcTemplate jdbc;

    public OrcamentoRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public Optional<OrcamentoModel> buscarPorId(long id) {
        return jdbc.query(SELECT + " WHERE o.id = ?", mapper, id).stream().findFirst();
    }

    @Override
    public Optional<OrcamentoModel> buscarPorIdTravando(long id) {
        return jdbc.query(SELECT + " WHERE o.id = ? FOR UPDATE OF o", mapper, id).stream().findFirst();
    }

    @Override
    public Optional<OrcamentoModel> buscarPorIdLocal(UUID idLocal) {
        return jdbc.query(SELECT + " WHERE o.id_local = ?", mapper, idLocal).stream().findFirst();
    }

    @Override
    public List<OrcamentoItemModel> itensAtivos(long orcamentoId) {
        return jdbc.query("SELECT * FROM orcamento_itens WHERE orcamento_id = ? AND ativo = true ORDER BY posicao, id",
                ITEM_MAPPER, orcamentoId);
    }

    @Override
    public Optional<Long> inserir(OrcamentoModel o) {
        return jdbc.query("INSERT INTO orcamentos (id_local, cliente_id, status, percentual_instalacao,"
                + " validade_dias, area_total_m2, valor_itens, valor_instalacao, valor_total, desconto, forma_pagamento, solicitar_nf,"
                + " descricao_cif) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) ON CONFLICT (id_local) DO NOTHING RETURNING id",
                (rs, n) -> rs.getLong("id"), o.getIdLocal(), o.getClienteId(), o.getStatus().name(),
                o.getPercentualInstalacao(), o.getValidadeDias(), o.getAreaTotalM2(), o.getValorItens(),
                o.getValorInstalacao(), o.getValorTotal(), o.getDesconto(), nomeForma(o), o.isSolicitarNf(), cifrador.cifrar(o.getDescricao())).stream().findFirst();
    }

    @Override
    public void atualizar(OrcamentoModel o) {
        jdbc.update("UPDATE orcamentos SET cliente_id = ?, descricao_cif = ?, percentual_instalacao = ?, validade_dias = ?,"
                + " area_total_m2 = ?, valor_itens = ?, valor_instalacao = ?, valor_total = ?, desconto = ?, forma_pagamento = ?, solicitar_nf = ?, versao = versao + 1,"
                + " atualizado_em = now(), editado_em = now() WHERE id = ?", o.getClienteId(), cifrador.cifrar(o.getDescricao()), o.getPercentualInstalacao(),
                o.getValidadeDias(), o.getAreaTotalM2(), o.getValorItens(), o.getValorInstalacao(), o.getValorTotal(),
                o.getDesconto(), nomeForma(o), o.isSolicitarNf(), o.getId());
    }

    private static String nomeForma(OrcamentoModel o) {
        return o.getFormaPagamento() == null ? null : o.getFormaPagamento().name();
    }

    @Override
    public void definirDataConclusao(long id, java.time.LocalDate data) {
        jdbc.update("UPDATE orcamentos SET data_conclusao = ?, atualizado_em = now() WHERE id = ?", data, id);
    }

    @Override
    public void definirSolicitarNf(long id, boolean solicitar) {
        jdbc.update("UPDATE orcamentos SET solicitar_nf = ?, atualizado_em = now() WHERE id = ?", solicitar, id);
    }

    @Override
    public void definirEditadoEm(long id, OffsetDateTime editadoEm) {
        jdbc.update("UPDATE orcamentos SET editado_em = ? WHERE id = ?", editadoEm, id);
    }

    @Override
    public List<OrcamentoModel> rascunhosDesde(OffsetDateTime desde) {
        return jdbc.query(SELECT + " WHERE o.ativo = true AND o.status = 'RASCUNHO' AND o.congelado_em IS NULL"
                + " AND (?::timestamptz IS NULL OR o.atualizado_em > ?) ORDER BY o.id", mapper, desde, desde);
    }

    @Override
    public List<Long> idsForaDeRascunhoDesde(OffsetDateTime desde) {
        return jdbc.queryForList("SELECT id FROM orcamentos WHERE (ativo = false OR status <> 'RASCUNHO'"
                + " OR congelado_em IS NOT NULL) AND GREATEST(atualizado_em, enviado_em, decidido_em, congelado_em) > ?"
                + " ORDER BY id", Long.class, desde);
    }

    @Override
    public long inserirItem(OrcamentoItemModel i) {
        return jdbc.queryForObject("INSERT INTO orcamento_itens (orcamento_id, posicao, tipo, material_id, vidro_nome,"
                + " vidro_preco_m2, largura_cm, altura_cm, quantidade, area_m2, valor_vidro, valor_item, produto,"
                + " modelo_peca, num_folhas, cor_ferragem)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id", Long.class, i.getOrcamentoId(),
                i.getPosicao(), i.getTipo().name(), i.getMaterialId(), i.getVidroNome(), i.getVidroPrecoM2(),
                i.getLarguraCm(), i.getAlturaCm(), i.getQuantidade(), i.getAreaM2(), i.getValorVidro(), i.getValorItem(),
                i.getProduto(), i.getModeloPeca(), i.getNumFolhas(), i.getCorFerragem());
    }

    @Override
    public void atualizarItem(OrcamentoItemModel i) {
        jdbc.update("UPDATE orcamento_itens SET posicao = ?, tipo = ?, material_id = ?, vidro_nome = ?, vidro_preco_m2 = ?,"
                + " largura_cm = ?, altura_cm = ?, quantidade = ?, area_m2 = ?, valor_vidro = ?, valor_item = ?,"
                + " produto = ?, modelo_peca = ?, num_folhas = ?, cor_ferragem = ? WHERE id = ?", i.getPosicao(), i.getTipo().name(), i.getMaterialId(), i.getVidroNome(), i.getVidroPrecoM2(),
                i.getLarguraCm(), i.getAlturaCm(), i.getQuantidade(), i.getAreaM2(), i.getValorVidro(), i.getValorItem(),
                i.getProduto(), i.getModeloPeca(), i.getNumFolhas(), i.getCorFerragem(), i.getId());
    }

    @Override
    public void inativarItem(long itemId) {
        jdbc.update("UPDATE orcamento_itens SET ativo = false WHERE id = ?", itemId);
    }

    @Override
    public void marcarEnviado(long id, OffsetDateTime enviadoEm, java.time.LocalDate validoAte) {
        jdbc.update("UPDATE orcamentos SET status = 'ENVIADO', enviado_em = ?, valido_ate = ? WHERE id = ?", enviadoEm, validoAte, id);
    }

    @Override
    public void registrarDecisao(long id, StatusOrcamento status, long usuarioId) {
        jdbc.update("UPDATE orcamentos SET status = ?, decidido_em = now(), decidido_por = ?, versao = versao + 1,"
                + " atualizado_em = now() WHERE id = ? AND status = 'ENVIADO'", status.name(), usuarioId, id);
    }

    @Override
    public void congelar(long id) {
        jdbc.update("UPDATE orcamentos SET congelado_em = now() WHERE id = ? AND congelado_em IS NULL", id);
    }

    @Override
    public boolean existePorCliente(long clienteId) {
        return Boolean.TRUE.equals(
                jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM orcamentos WHERE cliente_id = ?)", Boolean.class, clienteId));
    }

    @Override
    public boolean existePorMaterial(long materialId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM orcamento_itens WHERE material_id = ?)", Boolean.class, materialId));
    }

    @Override
    public List<HistoricoItemDTO> historicoDoCliente(long clienteId) {
        return jdbc.query("SELECT id, descricao_cif, status, valor_total, atualizado_em FROM orcamentos WHERE cliente_id = ?"
                + " ORDER BY atualizado_em DESC, id DESC", (rs, n) -> new HistoricoItemDTO(TipoHistorico.ORCAMENTO,
                rs.getLong("id"), cifrador.decifrar(rs.getString("descricao_cif")), StatusOrcamento.valueOf(rs.getString("status")).rotulo(),
                rs.getObject("valor_total", BigDecimal.class), rs.getObject("atualizado_em", OffsetDateTime.class)),
                clienteId);
    }
}
