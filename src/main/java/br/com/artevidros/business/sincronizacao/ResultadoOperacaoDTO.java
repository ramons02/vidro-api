package br.com.artevidros.business.sincronizacao;

import br.com.artevidros.business.orcamentos.OrcamentoDTO;
import java.util.UUID;

/** Resposta de uma operação; {@code clienteId} só vem em CRIAR_CLIENTE e {@code orcamento} nas demais, quando houver. */
public record ResultadoOperacaoDTO(UUID chave, ResultadoOperacao resultado, Long orcamentoId, String numeroFormatado,
        Integer versao, String valorTotal, boolean totalMudou, String mensagem, OrcamentoDTO orcamento, Long clienteId) {}
