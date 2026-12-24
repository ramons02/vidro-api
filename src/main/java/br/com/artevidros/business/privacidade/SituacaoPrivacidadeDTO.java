package br.com.artevidros.business.privacidade;

import java.util.Map;

/** Situação da proteção dos dados: identificador da chave e contagens, nunca valores nem a chave. */
public record SituacaoPrivacidadeDTO(String idChave, Map<String, Long> valoresPorChave, String fase,
        long pendentesMigracao, long solicitacoesAbertas) {}
