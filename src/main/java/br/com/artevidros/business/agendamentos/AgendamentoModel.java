package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.domains.BaseModel;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import lombok.Getter;
import lombok.Setter;

/** Compromisso de medição ou instalação, marcado por data e hora locais da empresa. */
@Getter
@Setter
public class AgendamentoModel extends BaseModel {
    private TipoAgendamento tipo;
    private Long clienteId;
    private Long orcamentoId;
    private LocalDate data;
    private LocalTime hora;
    private String endereco;
    private String observacao;
    private SituacaoAgendamento situacao = SituacaoAgendamento.AGENDADO;
    private OffsetDateTime canceladoEm;
    private Long usuarioId;
}
