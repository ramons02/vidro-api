package br.com.artevidros.business.agendamentos;

import br.com.artevidros.business.agendamentos.IAgendamentoRepository.Linha;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class AgendamentoMapper {
    static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    public AgendamentoDTO toDto(Linha linha, LocalDate hoje) {
        AgendamentoModel m = linha.agendamento();
        AgendamentoDTO d = new AgendamentoDTO();
        d.setId(m.getId());
        d.setAtivo(m.isAtivo());
        d.setTipo(m.getTipo());
        d.setCliente(new AgendamentoDTO.ClienteRef(m.getClienteId(), linha.clienteNome()));
        if (m.getOrcamentoId() != null) {
            d.setOrcamento(new AgendamentoDTO.OrcamentoRef(m.getOrcamentoId(),
                    String.format("#%04d", linha.orcamentoNumero())));
        }
        d.setData(m.getData());
        d.setHora(m.getHora().format(HORA));
        d.setEndereco(m.getEndereco());
        d.setObservacao(m.getObservacao());
        d.setSituacao(m.getSituacao());
        d.setRotuloDia(rotulo(m, hoje));
        return d;
    }

    static RotuloDia rotulo(AgendamentoModel m, LocalDate hoje) {
        if (m.getSituacao() != SituacaoAgendamento.AGENDADO) {
            return null;
        }
        if (m.getData().equals(hoje)) {
            return RotuloDia.HOJE;
        }
        return m.getData().equals(hoje.plusDays(1)) ? RotuloDia.AMANHA : null;
    }

    public AgendamentoModel toModel(AgendamentoRequest req, Long usuarioId) {
        AgendamentoModel m = new AgendamentoModel();
        m.setUsuarioId(usuarioId);
        aplicar(m, req);
        return m;
    }

    /** Aplica o corpo, já validado, ao modelo. */
    public void aplicar(AgendamentoModel m, AgendamentoRequest req) {
        m.setTipo(AgendamentoValidation.tipo(req.tipo()));
        m.setClienteId(req.clienteId());
        m.setOrcamentoId(req.orcamentoId());
        m.setData(req.data());
        m.setHora(AgendamentoValidation.hora(req.hora()));
        m.setEndereco(req.endereco().trim());
        m.setObservacao(req.observacao() == null || req.observacao().isBlank() ? null : req.observacao().trim());
    }
}
