package br.com.artevidros.business.sincronizacao;

import java.time.OffsetDateTime;
import org.springframework.stereotype.Component;

/**
 * Regra de conflito entre aparelhos (FR-013): com a versão-base igual à atual não há conflito; senão vale a edição
 * de horário mais recente, e o empate vale o servidor. O horário vindo do aparelho nunca passa de agora mais 5 minutos.
 */
@Component
public class ConflitoResolver {
    static final long TOLERANCIA_MINUTOS = 5;

    public enum Decisao { APLICAR, APLICAR_COM_AVISO, DESCARTAR }

    public Decisao decidir(Integer versaoBase, int versaoAtual, OffsetDateTime editadoEm,
            OffsetDateTime editadoEmServidor, OffsetDateTime agora) {
        if (versaoBase != null && versaoBase == versaoAtual) {
            return Decisao.APLICAR;
        }
        return limitar(editadoEm, agora).isAfter(editadoEmServidor) ? Decisao.APLICAR_COM_AVISO : Decisao.DESCARTAR;
    }

    /** Horário da edição limitado a agora mais a tolerância, contra relógio de aparelho adiantado. */
    public OffsetDateTime limitar(OffsetDateTime editadoEm, OffsetDateTime agora) {
        OffsetDateTime limite = agora.plusMinutes(TOLERANCIA_MINUTOS);
        return editadoEm.isAfter(limite) ? limite : editadoEm;
    }
}
