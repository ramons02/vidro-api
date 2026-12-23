package br.com.artevidros.business.recibos;

import java.math.BigDecimal;
import java.util.List;

/** Recibos do orçamento (ativos e cancelados), a soma dos ativos, o saldo e o valor sugerido para o próximo. */
public record ResumoRecibosDTO(List<ReciboDTO> recibos, BigDecimal valorTotal, BigDecimal somaRecibos,
        BigDecimal saldoSemRecibo, BigDecimal valorSugerido) {}
