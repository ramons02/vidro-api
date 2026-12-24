package br.com.artevidros.business.faturamento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IFaturamentoRepository {

    /** Limite vigente na data de referência: o de vigência mais recente que já começou, do ano ou de anos anteriores. */
    Optional<LimiteAplicavel> limiteAplicavel(int ano, LocalDate referencia);

    void salvarLimite(int ano, BigDecimal valor, LocalDate vigenciaInicio);

    Optional<LocalDate> buscarAbertura();

    void salvarAbertura(LocalDate dataAbertura);

    long inserirVenda(LocalDate data, BigDecimal valor, String descricao, long usuarioId);

    /** Devolve false quando a venda não existe ou já foi excluída. */
    boolean atualizarVenda(long id, LocalDate data, BigDecimal valor, String descricao);

    boolean excluirVenda(long id);

    Optional<VendaExternaDTO> buscarVenda(long id);

    List<VendaExternaDTO> listarVendas(LocalDate inicio, LocalDate fim);

    record LimiteAplicavel(int anoDoLimite, BigDecimal valor, LocalDate vigenciaInicio) {}
}
