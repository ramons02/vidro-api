package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-15 (T002): filtro por status e status inválido. FR-002, CA-2. */
class FiltroStatusTest extends AcompanhamentoTesteBase {

    @Test
    void cadaFiltroTrazSoOsOrcamentosDoStatus() throws Exception {
        long rascunho = rascunhoDe("Ana Souza", "Rascunho");
        long enviado = enviadoDe("Bruno Lima", "Enviado");
        long aprovado = enviadoDe("Carla Dias", "Aprovado");
        long recusado = enviadoDe("Diego Alves", "Recusado");
        assertThat(status(aprovarBruto(aprovado))).isEqualTo(200);
        assertThat(status(recusarBruto(recusado))).isEqualTo(200);

        assertThat(ids("status=RASCUNHO")).containsExactly(rascunho);
        assertThat(ids("status=ENVIADO")).containsExactly(enviado);
        assertThat(ids("status=APROVADO")).containsExactly(aprovado);
        assertThat(ids("status=RECUSADO")).containsExactly(recusado);
        assertThat(ids("")).hasSize(4);
        assertThat(listar("status=ENVIADO").get("total").asLong()).isEqualTo(1);
    }

    @Test
    void statusInvalidoRecebe400() throws Exception {
        for (String ruim : new String[] {"XYZ", "enviado", "ENVIADO%27%20OR%201=1"}) {
            MvcResult r = listarBruto("status=" + ruim);
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Status inválido.");
        }
    }

    @Test
    void statusVazioContaComoTodos() throws Exception {
        rascunhoDe("Ana Souza", "Rascunho");
        assertThat(ids("status=")).hasSize(1);
    }

    private java.util.List<Long> ids(String consulta) throws Exception {
        JsonNode itens = listar(consulta).get("itens");
        java.util.List<Long> ids = new java.util.ArrayList<>();
        itens.forEach(i -> ids.add(i.get("id").asLong()));
        return ids;
    }
}
