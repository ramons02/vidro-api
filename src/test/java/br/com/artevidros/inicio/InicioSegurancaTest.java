package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;

/** HU-23 (T008): 401 sem token e 403 com escopo TROCA_SENHA. FR-013. */
class InicioSegurancaTest extends InicioTesteBase {

    @Test
    void semTokenRecebe401() throws Exception {
        assertThat(status(mvc.perform(get("/api/inicio")).andReturn())).isEqualTo(401);
    }

    @Test
    void sessaoRestritaRecebe403() throws Exception {
        var r = mvc.perform(get("/api/inicio").header("Authorization", "Bearer " + tokenRestrito())).andReturn();
        assertThat(status(r)).isEqualTo(403);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Acesso negado.");
    }
}
