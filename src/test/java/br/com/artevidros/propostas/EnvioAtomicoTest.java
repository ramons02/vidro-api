package br.com.artevidros.propostas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.business.propostas.IPropostaPdfGerador;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

/** HU-13 (T014): falha ao gerar o PDF desfaz o envio inteiro. FR-014. */
class EnvioAtomicoTest extends PropostaTesteBase {
    @MockitoBean
    IPropostaPdfGerador gerador;

    @Test
    void falhaNoGeradorMantemRascunhoESemCongelar() throws Exception {
        when(gerador.gerar(any())).thenThrow(new IOException("falha simulada"));
        when(gerador.gerar(any(), any())).thenThrow(new IOException("falha simulada"));
        long id = orcamentoMisto();
        MvcResult r = enviarBruto(id);
        assertThat(status(r)).isEqualTo(500);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Não foi possível gerar a proposta. Tente novamente.");
        var o = jdbc.queryForMap("SELECT status, congelado_em, enviado_em, valido_ate FROM orcamentos WHERE id = ?", id);
        assertThat(o.get("status")).isEqualTo("RASCUNHO");
        assertThat(o.get("congelado_em")).isNull();
        assertThat(o.get("enviado_em")).isNull();
        assertThat(o.get("valido_ate")).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM propostas_pdf", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM proposta_links", Integer.class)).isZero();
        // o rascunho continua editável
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Box", null, umItem()), 1))))
                .isEqualTo(200);
    }

    @Test
    void falhaInesperadaTambemDesfazEnvioESemVazarDetalhe() throws Exception {
        when(gerador.gerar(any())).thenThrow(new IllegalStateException("detalhe interno secreto"));
        when(gerador.gerar(any(), any())).thenThrow(new IllegalStateException("detalhe interno secreto"));
        long id = orcamentoMisto();
        MvcResult r = enviarBruto(id);
        assertThat(status(r)).isEqualTo(500);
        assertThat(r.getResponse().getContentAsString()).doesNotContain("secreto");
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("RASCUNHO");
    }
}
