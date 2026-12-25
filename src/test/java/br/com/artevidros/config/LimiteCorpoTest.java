package br.com.artevidros.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.auth.IntegracaoBase;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

class LimiteCorpoTest extends IntegracaoBase {
    private static String grande(int bytes) {
        return "{\"email\":\"a@b.com\",\"senha\":\"" + "x".repeat(bytes) + "\"}";
    }

    private MvcResult enviar(String caminho, String corpo, String token) throws Exception {
        var rb = post(caminho).contentType(MediaType.APPLICATION_JSON).content(corpo);
        if (token != null) {
            rb.header("Authorization", "Bearer " + token);
        }
        return mvc.perform(rb).andReturn();
    }

    private void esperar413(MvcResult r, String ecoado) throws Exception {
        assertThat(r.getResponse().getStatus()).isEqualTo(413);
        String corpo = r.getResponse().getContentAsString();
        assertThat(corpo).contains("Requisição grande demais.").doesNotContain(ecoado);
    }

    @Test
    void rotasPublicasERotaDeLoginRecusamCorpoAcimaDe16Kb() throws Exception {
        esperar413(enviar("/api/auth/login", grande(20_000), null), "xxxxxxxxxx");
        esperar413(enviar("/api/auth/recuperar-senha", grande(20_000), null), "xxxxxxxxxx");
        esperar413(enviar("/api/auth/redefinir-senha", grande(20_000), null), "xxxxxxxxxx");
        // corpo legitimo pequeno continua passando (401 de credencial, nunca 413)
        assertThat(enviar("/api/auth/login", grande(100), null).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void rotaAutenticadaAceitaAteUmMegaERecusaAcima() throws Exception {
        criarUsuario("dono@exemplo.com.br", "Senha1234");
        String token = tokenDe("dono@exemplo.com.br", "Senha1234");
        esperar413(enviar("/api/clientes", "{\"nome\":\"" + "x".repeat(2 * 1024 * 1024) + "\"}", token), "xxxxxxxxxx");
        int status = enviar("/api/clientes", "{\"nome\":\"" + "x".repeat(2000) + "\"}", token).getResponse().getStatus();
        assertThat(status).isNotEqualTo(413);
    }

    @Test
    void semContentLengthOFluxoECortadoNoLimite() throws Exception {
        LimiteCorpoFilter filtro = new LimiteCorpoFilter(new ObjectMapper(), 1024, 128, 4096);
        byte[] corpo = new byte[500];
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        req.setContent(corpo);
        assertThatThrownBy(() -> filtro.doFilter(req, new MockHttpServletResponse(), (rq, rs) -> {
            ((HttpServletRequest) rq).getInputStream().readAllBytes();
        })).isInstanceOf(LimiteCorpoFilter.CorpoGrandeException.class);
        // dentro do limite: passa inteiro
        MockHttpServletRequest ok = new MockHttpServletRequest("POST", "/api/clientes") {
            @Override
            public long getContentLengthLong() {
                return -1;
            }
        };
        ok.setContent(corpo);
        long[] lidos = new long[1];
        filtro.doFilter(ok, new MockHttpServletResponse(), (rq, rs) -> {
            lidos[0] = ((HttpServletRequest) rq).getInputStream().readAllBytes().length;
        });
        assertThat(lidos[0]).isEqualTo(500);
    }

    @Test
    void limitesPorTipoDeRota() {
        LimiteCorpoFilter f = new LimiteCorpoFilter(new ObjectMapper(), 1_048_576, 16_384, 3_145_728);
        assertThat(f.limiteDe("/api/auth/login")).isEqualTo(16_384);
        assertThat(f.limiteDe("/api/publico/propostas/abc")).isEqualTo(16_384);
        assertThat(f.limiteDe("/api/orcamentos/12/projeto-3d/foto")).isEqualTo(3_145_728);
        assertThat(f.limiteDe("/api/orcamentos/12/projeto-3d/posicao")).isEqualTo(1_048_576);
        assertThat(f.limiteDe("/api/clientes")).isEqualTo(1_048_576);
    }

}
