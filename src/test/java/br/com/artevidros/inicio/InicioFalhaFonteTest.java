package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.business.financeiro.FinanceiroResumoService;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** HU-23 (T011): falha de uma fonte devolve 500 com mensagem padrão e sem detalhe. FR-011. */
class InicioFalhaFonteTest extends InicioTesteBase {

    @MockitoBean
    FinanceiroResumoService financeiro;

    @Test
    void falhaDeUmaFonteViraErro500Padrao() throws Exception {
        when(financeiro.totalAReceber()).thenThrow(new IllegalStateException("detalhe interno secreto"));
        var r = chamar(get("/api/inicio"));
        assertThat(status(r)).isEqualTo(500);
        assertThat(corpo(r).get("sucesso").asBoolean()).isFalse();
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Não foi possível carregar o resumo.");
        String texto = r.getResponse().getContentAsString();
        assertThat(texto).doesNotContain("secreto", "IllegalState", "at br.com");
    }
}
