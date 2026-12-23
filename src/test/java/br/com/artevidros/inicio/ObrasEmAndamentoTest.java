package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** HU-23 (T003): Aprovado sem entrega assinada conta como obra em andamento. FR-003, CA-1, SC-002. */
class ObrasEmAndamentoTest extends InicioTesteBase {

    @Test
    void aprovadoSemEntregaConta() throws Exception {
        aprovadoEm("10.00", "2026-12-05T12:00:00-03:00");
        aprovadoEm("10.00", "2026-10-05T12:00:00-03:00");
        orc("RASCUNHO", "10.00", null, null);
        orc("ENVIADO", "10.00", null, null);
        orc("RECUSADO", "10.00", "2026-12-05T12:00:00-03:00", null);
        assertThat(indicadores().get("obrasEmAndamento").asInt()).isEqualTo(2);
    }

    @Test
    void entregaAssinadaEncerraAObra() throws Exception {
        long entregue = aprovadoEm("10.00", "2026-12-05T12:00:00-03:00");
        aprovadoEm("10.00", "2026-12-06T12:00:00-03:00");
        jdbc.update("INSERT INTO entregas_obra (orcamento_id, assinatura_png, usuario_id) VALUES (?, ?, ?)", entregue,
                new byte[] {1, 2, 3}, usuarioId());
        assertThat(indicadores().get("obrasEmAndamento").asInt()).isEqualTo(1);
    }
}
