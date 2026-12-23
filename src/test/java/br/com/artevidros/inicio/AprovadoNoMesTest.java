package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/** HU-23 (T001): "Aprovado no mês" só soma Aprovados do mês corrente em America/Sao_Paulo. FR-003, FR-004, CA-1, SC-002. */
class AprovadoNoMesTest extends InicioTesteBase {

    @Test
    void somaSoOsAprovadosDoMesCorrente() throws Exception {
        aprovadoEm("1000.10", "2026-12-05T12:00:00-03:00");
        aprovadoEm("2000.20", "2026-12-22T09:00:00-03:00");
        aprovadoEm("500.00", "2026-11-30T12:00:00-03:00");
        aprovadoEm("700.00", "2027-01-02T12:00:00-03:00");
        orc("RECUSADO", "900.00", "2026-12-10T12:00:00-03:00", null);
        orc("ENVIADO", "800.00", null, null);
        assertThat(dec(indicadores().get("aprovadoNoMes"))).isEqualByComparingTo("3000.30");
        assertThat(indicadores().get("aprovadoNoMes").asString()).isEqualTo("3000.30");
    }

    @Test
    void vinteETresETrintaDoUltimoDiaEntraNoMesPeloFusoDeSaoPaulo() throws Exception {
        fixar(LocalDateTime.of(2026, 12, 31, 23, 45));
        aprovadoEm("100.00", "2026-12-31T23:30:00-03:00");
        aprovadoEm("50.00", "2026-12-01T00:00:00-03:00");
        aprovadoEm("10.00", "2026-11-30T23:59:59-03:00");
        assertThat(indicadores().get("aprovadoNoMes").asString()).isEqualTo("150.00");
    }

    @Test
    void viradaDeMesZeraOIndicador() throws Exception {
        aprovadoEm("100.00", "2026-12-31T23:30:00-03:00");
        fixar(LocalDateTime.of(2027, 1, 1, 0, 0));
        assertThat(indicadores().get("aprovadoNoMes").asString()).isEqualTo("0.00");
        assertThat(inicio().get("mesReferencia").asString()).isEqualTo("2027-01");
    }

    @Test
    void orcamentoInativoNaoConta() throws Exception {
        long id = aprovadoEm("100.00", "2026-12-05T12:00:00-03:00");
        jdbc.update("UPDATE orcamentos SET ativo = false WHERE id = ?", id);
        assertThat(indicadores().get("aprovadoNoMes").asString()).isEqualTo("0.00");
    }
}
