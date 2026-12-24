package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IFaturamentoRepository {

    /** Limite do ano ou, se não houver, o do último ano anterior cadastrado. */
    Optional<LimiteAplicavel> limiteAplicavel(int ano);

    void salvarLimite(int ano, BigDecimal valor);

    long inserirVenda(LocalDate data, BigDecimal valor, String descricao, long usuarioId);

    /** Devolve false quando a venda não existe ou já foi excluída. */
    boolean atualizarVenda(long id, LocalDate data, BigDecimal valor, String descricao);

    boolean excluirVenda(long id);

    Optional<VendaExternaDTO> buscarVenda(long id);

    List<VendaExternaDTO> listarVendas(LocalDate inicio, LocalDate fim);

    record LimiteAplicavel(int anoDoLimite, BigDecimal valor) {}
}
