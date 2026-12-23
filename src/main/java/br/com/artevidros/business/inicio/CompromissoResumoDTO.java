package br.com.artevidros.business.inicio;

import java.time.OffsetDateTime;

/** Compromisso como aparece em "Próximos compromissos". */
public record CompromissoResumoDTO(Long id, String tipo, String clienteNome, OffsetDateTime dataHora) {}
