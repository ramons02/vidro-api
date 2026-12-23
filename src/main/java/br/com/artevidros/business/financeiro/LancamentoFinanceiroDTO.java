package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.dtos.BaseDTO;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Lançamento como a tela o enxerga. O valor trafega como texto decimal com ponto, por exemplo "925.00". */
@Getter
@Setter
public class LancamentoFinanceiroDTO extends BaseDTO {
    private Long orcamentoId;
    private TipoLancamento tipo;
    private SituacaoLancamento situacao;
    private LocalDate dataLancamento;
    private LocalDate vencimento;
    private String valor;
    private String descricao;
    /** Avisos que não bloqueiam, como "Receitas acima do valor da obra."; vazio quando não há. */
    private List<String> avisos = List.of();
}
