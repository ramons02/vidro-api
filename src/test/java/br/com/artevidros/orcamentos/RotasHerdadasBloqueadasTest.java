package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** HU-15 (T009): inativar e excluir orçamento não existem; o status só muda pela decisão. FR-010. */
class RotasHerdadasBloqueadasTest extends AcompanhamentoTesteBase {

    @Test
    void toggleStatusEExclusaoRespondem404Ou405SemAlterarNada() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        String base = "/api/orcamentos/" + id;
        for (MockHttpServletRequestBuilder req : new MockHttpServletRequestBuilder[] {patch(base + "/toggle-status"),
                put(base + "/toggle-status"), post(base + "/toggle-status"), delete(base), patch(base), delete(base + "/aprovar")}) {
            int s = status(mvc.perform(req.header("Authorization", "Bearer " + token)).andReturn());
            assertThat(s).isIn(404, 405);
        }
        assertThat(jdbc.queryForObject("SELECT ativo FROM orcamentos WHERE id = ?", Boolean.class, id)).isTrue();
        assertThat(statusDe(id)).isEqualTo("ENVIADO");
        assertThat(listar("").get("total").asLong()).isEqualTo(1);
    }
}
