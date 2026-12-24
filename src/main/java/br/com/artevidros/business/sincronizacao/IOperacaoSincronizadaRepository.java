package br.com.artevidros.business.sincronizacao;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IOperacaoSincronizadaRepository {

    /** Trava a chave até o fim da transação, para que dois envios iguais e simultâneos se enfileirem. */
    void travarChave(UUID chave);

    Optional<OperacaoSincronizadaModel> buscarPorChave(UUID chave);

    void inserir(OperacaoSincronizadaModel operacao);

    /** Orçamentos cuja edição outro aparelho substituiu por uma mais recente depois de {@code desde}. */
    List<Long> orcamentosSubstituidosPorOutroAparelho(OffsetDateTime desde, UUID dispositivoId, String mensagem);

    /** Apaga as operações guardadas antes do limite (retenção de 30 dias, LGPD). */
    int apagarAnterioresA(java.time.OffsetDateTime limite);
}
