package br.com.artevidros.business.sincronizacao;

import java.time.OffsetDateTime;
import java.util.List;

public interface IRemocaoSincronizacaoRepository {

    /** Ids removidos de vez da entidade ({@code clientes}, {@code materiais}, {@code linhas} ou {@code tipologias}). */
    List<Long> removidosDesde(String entidade, OffsetDateTime desde);
}
