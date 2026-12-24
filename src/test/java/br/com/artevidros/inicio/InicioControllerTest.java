package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-23 (T007): {@code GET /api/inicio} com o envelope e os campos do InicioDTO. FR-001, FR-002. */
class InicioControllerTest extends InicioTesteBase {

    @Test
    void devolveOResumoCompleto() throws Exception {
        aprovadoEm("38450.00", "2026-12-05T12:00:00-03:00");
        marcar("2026-12-24", "14:00");
        MvcResult r = chamar(get("/api/inicio"));
        assertThat(status(r)).isEqualTo(200);
        JsonNode c = corpo(r);
        assertThat(c.get("sucesso").asBoolean()).isTrue();
        assertThat(c.get("mensagem").asString()).isEqualTo("Resumo carregado.");
        JsonNode d = c.get("dados");
        assertThat(d.get("usuarioNome").asString()).isEqualTo("Usuário Teste");
        assertThat(d.get("mesReferencia").asString()).isEqualTo("2026-12");
        assertThat(d.get("geradoEm").asString()).startsWith("2026-12-23T10:00");
        assertThat(d.get("indicadores").get("aprovadoNoMes").asString()).isEqualTo("38450.00");
        assertThat(d.get("indicadores").get("obrasEmAndamento").asInt()).isEqualTo(1);
        assertThat(d.get("ultimosOrcamentos")).hasSize(1);
        assertThat(d.get("proximosCompromissos")).hasSize(1);
        assertThat(d.propertyNames()).containsExactlyInAnyOrder("usuarioNome", "mesReferencia", "indicadores",
                "ultimosOrcamentos", "proximosCompromissos", "geradoEm");
    }
}
