package br.com.artevidros.business.agendamentos;

import java.time.LocalDate;

/** Corpo de criação e de edição. A hora chega como texto HH:mm. */
public record AgendamentoRequest(String tipo, Long clienteId, Long orcamentoId, LocalDate data, String hora,
        String endereco, String observacao) {}
