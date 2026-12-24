package br.com.artevidros.business.financeiro;

import br.com.artevidros.core.domains.BaseModel;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

/** Receita ou despesa de uma obra (orçamento Aprovado). Despesa é sempre realizada; a prevista só vale para receita. */
@Getter
@Setter
public class LancamentoFinanceiroModel extends BaseModel {
    private Long orcamentoId;
    private TipoLancamento tipo;
    private SituacaoLancamento situacao;
    private LocalDate dataLancamento;
    private LocalDate vencimento;
    private BigDecimal valor;
    private String descricao;
    private Long usuarioId;
}
