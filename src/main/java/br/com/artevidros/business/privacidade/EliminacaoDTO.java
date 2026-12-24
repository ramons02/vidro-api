package br.com.artevidros.business.privacidade;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;

/** Resultado da eliminação: {@code ELIMINADO} (apagado de vez) ou {@code ANONIMIZADO} (com retenção legal em {@code reterAte}). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EliminacaoDTO(String resultado, LocalDate reterAte) {}
