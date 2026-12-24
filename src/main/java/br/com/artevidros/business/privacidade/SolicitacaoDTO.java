package br.com.artevidros.business.privacidade;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Pedido do titular com o prazo legal (15 dias a partir do recebimento) para os abertos. */
public record SolicitacaoDTO(Long id, String tipo, String titularTipo, Long titularId, LocalDate recebidaEm,
        OffsetDateTime atendidaEm, String resultado, LocalDate reterAte, Long diasRestantes) {}
