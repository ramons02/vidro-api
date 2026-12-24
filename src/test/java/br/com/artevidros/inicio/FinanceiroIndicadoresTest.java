package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import br.com.artevidros.business.financeiro.FinanceiroResumoService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** HU-23 (T003): "A receber" vem de {@code FinanceiroResumoService.totalAReceber()}, sem recalcular. FR-003, CA-1. */
class FinanceiroIndicadoresTest extends InicioTesteBase {

    @MockitoBean
    FinanceiroResumoService financeiro;

    @Test
    void usaOTotalDoFinanceiro() throws Exception {
        when(financeiro.totalAReceber()).thenReturn(new BigDecimal("11200.50"));
        assertThat(indicadores().get("aReceber").asString()).isEqualTo("11200.50");
    }

    @Test
    void totalZeroSaiComDuasCasas() throws Exception {
        when(financeiro.totalAReceber()).thenReturn(BigDecimal.ZERO);
        assertThat(indicadores().get("aReceber").asString()).isEqualTo("0.00");
    }
}
