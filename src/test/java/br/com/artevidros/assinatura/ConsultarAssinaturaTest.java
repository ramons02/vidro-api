package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-14 (T011): consulta da assinatura sem IP, aparelho nem hash. */
class ConsultarAssinaturaTest extends AssinaturaTesteBase {

    @Test
    void devolveODtoSemDadosInternos() throws Exception {
        long id = orcamentoEnviado();
        byte[] png = ImagensTeste.traco();
        assinarBruto(id, png);
        MvcResult r = consultarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        JsonNode dto = corpo(r).get("dados");
        assertThat(dto.get("assinadoPor").asString()).isEqualTo("Maria Fernandes");
        assertThat(dto.get("imagemPng").asString()).isEqualTo(Base64.getEncoder().encodeToString(png));
        assertThat(dto.get("assinadoEm").asString()).contains("-03:00");
        String bruto = r.getResponse().getContentAsString();
        assertThat(bruto).doesNotContain(IP).doesNotContain(APARELHO).doesNotContain("ip\"").doesNotContain("aparelho")
                .doesNotContain("documentoHash").doesNotContain("documento_hash");
    }

    @Test
    void naoAssinadaRecebe404() throws Exception {
        long id = orcamentoEnviado();
        MvcResult r = consultarBruto(id);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Proposta ainda não assinada.");
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        assertThat(status(consultarBruto(987654321L))).isEqualTo(404);
    }
}
