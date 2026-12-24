package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import br.com.artevidros.business.propostas.PropostaPdfGerador;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MvcResult;

/** HU-14 (T010): falha ao gerar o PDF assinado não grava a assinatura. FR-006. */
class AssinaturaAtomicaTest extends AssinaturaTesteBase {
    @MockitoSpyBean
    PropostaPdfGerador gerador;

    @Test
    void falhaNoPdfAssinadoNaoGravaNada() throws Exception {
        long id = orcamentoEnviado();
        doThrow(new IOException("falha simulada")).when(gerador).gerarAssinada(any(), any());
        doThrow(new IOException("falha simulada")).when(gerador).gerarAssinada(any(), any(), any());
        MvcResult r = assinarBruto(id);
        assertThat(status(r)).isEqualTo(500);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Não foi possível registrar a assinatura. Tente novamente.");
        assertThat(totalAssinaturas(id)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf WHERE orcamento_id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(corpo(propostaBruta(id)).get("dados").get("assinatura").isNull()).isTrue();
    }
}
