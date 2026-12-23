package br.com.artevidros.business.propostas;

import br.com.artevidros.business.orcamentos.StatusOrcamento;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Resultado do envio: o link público, a mensagem pronta e a URL que abre o WhatsApp. */
public record EnvioDTO(StatusOrcamento status, OffsetDateTime enviadoEm, LocalDate validoAte, String linkPublico,
        String mensagem, String urlWhatsapp) {}
