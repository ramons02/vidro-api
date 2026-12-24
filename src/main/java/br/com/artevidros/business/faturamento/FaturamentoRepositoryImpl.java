package br.com.artevidros.business.faturamento;

import br.com.artevidros.core.seguranca.CifradorCampo;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class FaturamentoRepositoryImpl implements IFaturamentoRepository {
    private final JdbcTemplate jdbc;
    private final RowMapper<VendaExternaDTO> mapper = (rs, n) -> new VendaExternaDTO(rs.getLong("id"),
            rs.getObject("data_venda", LocalDate.class), rs.getBigDecimal("valor"),
            this.cifrador.ler(rs.getString("descricao_cif"), rs.getString("descricao")));
    private CifradorCampo cifrador;

    public FaturamentoRepositoryImpl(JdbcTemplate jdbc, CifradorCampo cifrador) {
        this.jdbc = jdbc;
        this.cifrador = cifrador;
    }

    @Override
    public Optional<LimiteAplicavel> limiteAplicavel(int ano, LocalDate referencia) {
        return jdbc.query("SELECT ano, valor, vigencia_inicio FROM limites_mei WHERE ativo AND ano <= ?"
                + " AND COALESCE(vigencia_inicio, make_date(ano, 1, 1)) <= ?"
                + " ORDER BY COALESCE(vigencia_inicio, make_date(ano, 1, 1)) DESC LIMIT 1",
                (rs, n) -> new LimiteAplicavel(rs.getInt("ano"), rs.getBigDecimal("valor"),
                        rs.getObject("vigencia_inicio", LocalDate.class)), ano, referencia).stream().findFirst();
    }

    @Override
    public void salvarLimite(int ano, BigDecimal valor, LocalDate vigenciaInicio) {
        jdbc.update("INSERT INTO limites_mei (ano, valor, vigencia_inicio) VALUES (?, ?, ?) ON CONFLICT (ano) DO UPDATE SET"
                + " valor = EXCLUDED.valor, vigencia_inicio = EXCLUDED.vigencia_inicio, ativo = true", ano, valor, vigenciaInicio);
    }

    @Override
    public Optional<LocalDate> buscarAbertura() {
        return jdbc.query("SELECT data_abertura FROM configuracao_mei WHERE unico AND data_abertura IS NOT NULL",
                (rs, n) -> rs.getObject("data_abertura", LocalDate.class)).stream().findFirst();
    }

    @Override
    public void salvarAbertura(LocalDate dataAbertura) {
        jdbc.update("INSERT INTO configuracao_mei (data_abertura) VALUES (?) ON CONFLICT (unico) DO UPDATE SET"
                + " data_abertura = EXCLUDED.data_abertura", dataAbertura);
    }

    @Override
    public long inserirVenda(LocalDate data, BigDecimal valor, String descricao, long usuarioId) {
        return jdbc.queryForObject("INSERT INTO vendas_externas (data_venda, valor, descricao, usuario_id, descricao_cif)"
                + " VALUES (?, ?, ?, ?, ?) RETURNING id", Long.class, data, valor, descricao, usuarioId,
                cifrador.cifrar(descricao));
    }

    @Override
    public boolean atualizarVenda(long id, LocalDate data, BigDecimal valor, String descricao) {
        return jdbc.update("UPDATE vendas_externas SET data_venda = ?, valor = ?, descricao = ?, descricao_cif = ?"
                + " WHERE id = ? AND ativo", data, valor, descricao, cifrador.cifrar(descricao), id) > 0;
    }

    @Override
    public boolean excluirVenda(long id) {
        return jdbc.update("UPDATE vendas_externas SET ativo = false WHERE id = ? AND ativo", id) > 0;
    }

    @Override
    public Optional<VendaExternaDTO> buscarVenda(long id) {
        return jdbc.query("SELECT id, data_venda, valor, descricao, descricao_cif FROM vendas_externas WHERE id = ? AND ativo", mapper, id)
                .stream().findFirst();
    }

    @Override
    public List<VendaExternaDTO> listarVendas(LocalDate inicio, LocalDate fim) {
        return jdbc.query("SELECT id, data_venda, valor, descricao, descricao_cif FROM vendas_externas WHERE ativo AND data_venda >= ?"
                + " AND data_venda < ? ORDER BY data_venda DESC, id DESC", mapper, inicio, fim);
    }
}
