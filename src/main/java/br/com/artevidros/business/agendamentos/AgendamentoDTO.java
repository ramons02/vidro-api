package br.com.artevidros.business.agendamentos;

import br.com.artevidros.core.dtos.BaseDTO;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Compromisso como a tela o enxerga. Hora como "HH:mm" e orçamento nulo quando não há vínculo. */
@Getter
@Setter
public class AgendamentoDTO extends BaseDTO {
    private TipoAgendamento tipo;
    private ClienteRef cliente;
    private OrcamentoRef orcamento;
    private LocalDate data;
    private String hora;
    private String endereco;
    private String observacao;
    private SituacaoAgendamento situacao;
    private RotuloDia rotuloDia;
    /** Avisos que não bloqueiam, como "Já existe compromisso neste horário."; vazio quando não há. */
    private List<String> avisos = List.of();

    public record ClienteRef(Long id, String nome) {}

    public record OrcamentoRef(Long id, String numero) {}
}
