package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** HU-14 (T012): Administrador obrigatório; imagem, IP e aparelho fora do log. FR-011, SC-006. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaAssinaturaTest extends AssinaturaTesteBase {

    @Test
    void semTokenRecebe401ESemGravar() throws Exception {
        long id = orcamentoEnviado();
        assertThat(mvc.perform(get("/api/orcamentos/" + id + "/assinatura")).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(mvc.perform(post("/api/orcamentos/" + id + "/assinatura").contentType("application/json")
                .content(corpoAssinatura(ImagensTeste.traco()))).andReturn().getResponse().getStatus()).isEqualTo(401);
        assertThat(totalAssinaturas(id)).isZero();
    }

    @Test
    void sessaoRestritaRecebe403() throws Exception {
        long id = orcamentoEnviado();
        String restrito = tokenRestrito();
        assertThat(status(mvc.perform(get("/api/orcamentos/" + id + "/assinatura").header("Authorization", "Bearer " + restrito))
                .andReturn())).isEqualTo(403);
        assertThat(status(mvc.perform(post("/api/orcamentos/" + id + "/assinatura").header("Authorization", "Bearer " + restrito)
                .contentType("application/json").content(corpoAssinatura(ImagensTeste.traco()))).andReturn())).isEqualTo(403);
        assertThat(totalAssinaturas(id)).isZero();
    }

    @Test
    void naoExistemRotasDeAlteracaoOuExclusao() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        for (var req : new org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder[] {
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/orcamentos/" + id + "/assinatura"),
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/orcamentos/" + id + "/assinatura"),
                org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch("/api/orcamentos/" + id + "/assinatura")}) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + token).contentType("application/json")
                    .content("{}")).andReturn())).isEqualTo(405);
        }
        assertThat(totalAssinaturas(id)).isEqualTo(1);
    }

    @Test
    void imagemIpEAparelhoNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        long id = orcamentoEnviado();
        byte[] png = ImagensTeste.traco();
        assinarBruto(id, png);
        assinarBruto(id, png);
        assinarBruto(id, ImagensTeste.jpeg());
        consultarBruto(id);
        String log = saida.getAll();
        String b64 = Base64.getEncoder().encodeToString(png);
        assertThat(log).doesNotContain(b64.substring(0, 60)).doesNotContain(IP).doesNotContain(APARELHO)
                .doesNotContain("Maria Fernandes");
    }
}
