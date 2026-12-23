package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.dtos.ErroCampo;
import java.time.LocalDate;
import java.util.List;

public interface IAgendamentoValidation {

    /** Erros de formato do corpo; vazio quando válido. */
    List<ErroCampo> validarRequest(AgendamentoRequest req);

    /** Recusa data anterior a hoje; na edição só quando a data muda ({@code dataAtual} é a gravada, nula na criação). */
    void validarData(LocalDate data, LocalDate dataAtual, LocalDate hoje);

    /** Recusa cliente inexistente ou inativo. */
    void validarCliente(boolean ativo);

    /** Recusa orçamento de outro cliente e instalação ligada a orçamento não Aprovado. */
    void validarOrcamento(TipoAgendamento tipo, long clienteId, IAgendamentoRepository.OrcamentoRef orcamento);
}
