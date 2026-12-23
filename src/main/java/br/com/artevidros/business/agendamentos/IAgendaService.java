package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.services.IGenericService;
import java.util.List;

public interface IAgendaService extends IGenericService<AgendamentoDTO> {

    AgendamentoDTO criar(AgendamentoRequest req, Long usuarioId);

    AgendamentoDTO atualizar(Long id, AgendamentoRequest req);

    /** Cancela sem apagar; idempotente. */
    AgendamentoDTO cancelar(Long id);

    /** Agenda de hoje em diante (ou do período), ordenada por data, hora e id. */
    List<AgendamentoDTO> listar(java.time.LocalDate de, java.time.LocalDate ate, boolean incluirCancelados,
            Integer limite, Long orcamentoId);

    /** Próximos compromissos agendados a partir de agora, para a tela Início (HU-23). */
    List<AgendamentoDTO> proximos(int limite);
}
