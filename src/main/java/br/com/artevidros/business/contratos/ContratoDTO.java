package br.com.artevidros.business.contratos;

import java.math.BigDecimal;
import java.time.LocalDate;

/** {@code whatsappCliente} é lido do cadastro na hora (só dígitos) e nunca gravado. */
public record ContratoDTO(Long id, Long orcamentoId, String numeroOrcamento, String contratada, String contratante,
        String contratanteComplemento, String titulo, String texto, BigDecimal valorTotal,
        BigDecimal entradaPercentual, BigDecimal valorEntrada, BigDecimal valorRestante, int prazoDiasUteis,
        int garantiaMeses, LocalDate emitidoEm, String whatsappCliente) {}
