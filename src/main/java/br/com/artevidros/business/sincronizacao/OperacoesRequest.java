package br.com.artevidros.business.sincronizacao;

import java.time.OffsetDateTime;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** Lote de operações do aparelho, no máximo 50 por chamada. {@code dados} segue o pedido do módulo de cada tipo. */
public record OperacoesRequest(String dispositivoId, List<Operacao> operacoes) {

    public record Operacao(String chave, String tipo, String idLocal, Long orcamentoId, Integer versaoBase,
            OffsetDateTime editadoEm, String valorTotalPrevia, String clienteIdLocal, JsonNode dados) {}
}
