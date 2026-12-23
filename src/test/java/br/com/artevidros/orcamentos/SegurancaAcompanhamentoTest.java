package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-15 (T010): Administrador obrigatório; nenhum nome de cliente nem valor em log. FR-011. */
@ExtendWith(OutputCaptureExtension.class)
class SegurancaAcompanhamentoTest extends AcompanhamentoTesteBase {

    @Test
    void semTokenRecebe401ESemAlterarStatus() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        for (MockHttpServletRequestBuilder req : new MockHttpServletRequestBuilder[] {get("/api/orcamentos"),
                post("/api/orcamentos/" + id + "/aprovar"), post("/api/orcamentos/" + id + "/recusar")}) {
            assertThat(status(mvc.perform(req).andReturn())).isEqualTo(401);
        }
        assertThat(statusDe(id)).isEqualTo("ENVIADO");
    }

    @Test
    void sessaoRestritaRecebe403() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        String restrito = tokenRestrito();
        for (MockHttpServletRequestBuilder req : new MockHttpServletRequestBuilder[] {get("/api/orcamentos"),
                post("/api/orcamentos/" + id + "/aprovar"), post("/api/orcamentos/" + id + "/recusar")}) {
            assertThat(status(mvc.perform(req.header("Authorization", "Bearer " + restrito)).andReturn())).isEqualTo(403);
        }
        assertThat(statusDe(id)).isEqualTo("ENVIADO");
    }

    @Test
    void nomesEBuscaNaoAparecemNoLog(CapturedOutput saida) throws Exception {
        long id = enviadoDe("Zuleica Quaresma", "Janela panoramica");
        listar("busca=Zuleica");
        listar("busca=" + "Quaresma");
        aprovarBruto(id);
        recusarBruto(id);
        String log = saida.getAll();
        assertThat(log).doesNotContain("Zuleica").doesNotContain("Quaresma").doesNotContain("panoramica");
    }
}
