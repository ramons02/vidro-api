package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import br.com.artevidros.business.sincronizacao.RelogioSincronizacao;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** HU-22 (T012): o horário da edição vindo do aparelho nunca passa de agora mais 5 minutos. FR-013. */
class RelogioTest extends SincronizacaoTesteBase {
    private static final OffsetDateTime AGORA = OffsetDateTime.parse("2026-12-23T10:00:00-03:00");

    @MockitoBean
    RelogioSincronizacao relogio;

    @BeforeEach
    void fixar() {
        when(relogio.agora()).thenReturn(AGORA);
    }

    @Test
    void horarioNoFuturoDistanteFicaEmAgoraMaisCincoMinutos() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), AGORA.plusDays(2), "Relógio errado").get("orcamentoId").asLong();
        assertThat(editadoEmDe(id).toInstant()).isEqualTo(AGORA.plusMinutes(5).toInstant());
    }

    @Test
    void horarioDentroDaToleranciaFicaComoVeio() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), AGORA.plusMinutes(4), "Quase agora").get("orcamentoId").asLong();
        assertThat(editadoEmDe(id).toInstant()).isEqualTo(AGORA.plusMinutes(4).toInstant());
    }

    @Test
    void relogioAdiantadoNaoGanhaDeEdicaoRealMaisNova() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), AGORA.minusHours(2), "Original").get("orcamentoId").asLong();
        fixarEditadoEm(id, AGORA.plusMinutes(6));
        // o aparelho diz que editou daqui a 2 dias; o limite é agora + 5 min, ainda antes da edição do servidor
        var r = enviarUma(APARELHO_B, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 9, AGORA.plusDays(2), null,
                dadosOrcamento("Adiantado")));
        assertThat(r.get("resultado").asString()).isEqualTo("DESCARTADA_POR_CONFLITO");
    }
}
