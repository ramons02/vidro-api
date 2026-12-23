package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.repositories.IGenericRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface IAgendamentoRepository extends IGenericRepository<AgendamentoModel> {

    /** Compromisso com o nome do cliente e o número do orçamento, para a tela. */
    record Linha(AgendamentoModel agendamento, String clienteNome, Integer orcamentoNumero) {}

    /** Orçamento visto pela agenda: dono e situação. */
    record OrcamentoRef(long id, long clienteId, String status) {}

    /** Filtros da listagem; {@code de} e {@code ate} nulos não limitam; {@code orcamentoId} nulo lista todos. */
    record Filtro(LocalDate de, LocalDate ate, boolean incluirCancelados, Long orcamentoId, int limite) {}

    Optional<Linha> linhaPorId(long id);

    /** Ordenada por data, hora e id. */
    List<Linha> listar(Filtro filtro);

    /** Agendados com data e hora a partir do instante informado, ordenados por data, hora e id. */
    List<Linha> proximos(LocalDate data, LocalTime hora, int limite);

    /** Há outro compromisso agendado na mesma data e hora (o de {@code exceto} não conta). */
    boolean existeNoHorario(LocalDate data, LocalTime hora, Long exceto);

    boolean clienteAtivo(long clienteId);

    Optional<OrcamentoRef> orcamento(long orcamentoId);

    /** Marca como cancelado, gravando o instante. */
    void cancelar(long id);
}
