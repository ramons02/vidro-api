package br.com.artevidros.business.financeiro;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.util.List;

/** Obra (orçamento Aprovado) para escolher no lançamento. Situação: EM_ANDAMENTO ou CONCLUIDA. */
public record ObraDTO(long orcamentoId, String numero, String cliente, String descricao,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valorTotal, String situacao) {

    /** Obra com os totais e os lançamentos ativos, por data. */
    public record Detalhe(ObraDTO obra, Totais totais, List<LancamentoFinanceiroDTO> lancamentos) {}

    public record Totais(@JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receita,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal custo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal lucro,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal recebido,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo) {}
}
