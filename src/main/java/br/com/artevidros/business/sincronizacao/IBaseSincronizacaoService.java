package br.com.artevidros.business.sincronizacao;

public interface IBaseSincronizacaoService {

    /**
     * Monta a base do aparelho. {@code desde} (ISO 8601) ausente significa base completa; {@code dispositivoId} ausente
     * não exclui avisos de nenhum aparelho.
     */
    BaseSincronizacaoDTO montar(String desde, String dispositivoId);
}
