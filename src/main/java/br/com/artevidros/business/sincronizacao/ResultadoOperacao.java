package br.com.artevidros.business.sincronizacao;

/** Desfecho de uma operação enviada pelo aparelho. */
public enum ResultadoOperacao {
    APLICADA, APLICADA_COM_AVISO, DESCARTADA_POR_CONFLITO, REJEITADA
}
