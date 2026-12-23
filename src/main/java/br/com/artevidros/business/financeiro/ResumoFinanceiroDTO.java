package br.com.artevidros.business.financeiro;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Resumo do período, calculado e não guardado. Valores monetários saem como texto decimal com ponto. */
public record ResumoFinanceiroDTO(Periodo periodo, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receitas,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal despesas,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal lucro,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal margemPercentual, List<ReceitaMesDTO> receitaMensal,
        List<LucroObraDTO> lucroPorObra, List<SaldoObraDTO> saldoPendente) {

    public record Periodo(LocalDate de, LocalDate ate) {}

    public record ReceitaMesDTO(String mes, @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receita) {}

    public record LucroObraDTO(long orcamentoId, String numero, String cliente, String descricao,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal receita,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal custo,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal lucro, boolean prejuizo) {}

    public record SaldoObraDTO(long orcamentoId, String numero, String cliente, String descricao,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal valorObra,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal recebido,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal saldo, LocalDate proximoVencimento,
            boolean vencido) {}
}
