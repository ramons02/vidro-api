package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-20 (T003): criação válida e campos obrigatórios. FR-002, CA-2 e SC-004. */
class AgendamentoCriacaoTest extends AgendamentoTesteBase {
    private static final String OBRIGATORIOS = "Informe o tipo, o cliente, a data, a hora e o endereço.";

    @Test
    void criaMedicaoValidaEDevolveODto() throws Exception {
        MvcResult r = chamarJson(post("/api/agendamentos"),
                corpoAg("MEDICAO", clienteId, null, "2026-12-24", "14:00", ENDERECO, "Levar trena"));
        assertThat(status(r)).isEqualTo(201);
        JsonNode corpo = corpo(r);
        assertThat(corpo.get("mensagem").asString()).isEqualTo("Compromisso marcado.");
        JsonNode d = corpo.get("dados");
        assertThat(d.get("tipo").asString()).isEqualTo("MEDICAO");
        assertThat(d.get("cliente").get("id").asLong()).isEqualTo(clienteId);
        assertThat(d.get("cliente").get("nome").asString()).isEqualTo("Maria Fernandes");
        assertThat(d.get("orcamento").isNull()).isTrue();
        assertThat(d.get("data").asString()).isEqualTo("2026-12-24");
        assertThat(d.get("hora").asString()).isEqualTo("14:00");
        assertThat(d.get("endereco").asString()).isEqualTo(ENDERECO);
        assertThat(d.get("observacao").asString()).isEqualTo("Levar trena");
        assertThat(d.get("situacao").asString()).isEqualTo("AGENDADO");
        assertThat(d.get("rotuloDia").asString()).isEqualTo("AMANHA");
        assertThat(d.get("avisos")).isEmpty();
        assertThat(total()).isEqualTo(1);
    }

    @Test
    void recusaCadaCampoObrigatorioAusente() throws Exception {
        String[] corpos = {
            corpoAg(null, clienteId, null, "2026-12-24", "14:00", ENDERECO, null),
            corpoAg("MEDICAO", null, null, "2026-12-24", "14:00", ENDERECO, null),
            corpoAg("MEDICAO", clienteId, null, null, "14:00", ENDERECO, null),
            corpoAg("MEDICAO", clienteId, null, "2026-12-24", null, ENDERECO, null),
            corpoAg("MEDICAO", clienteId, null, "2026-12-24", "14:00", null, null),
            corpoAg("MEDICAO", clienteId, null, "2026-12-24", "14:00", "   ", null),
            corpoAg("OUTRO", clienteId, null, "2026-12-24", "14:00", ENDERECO, null)};
        for (String c : corpos) {
            MvcResult r = chamarJson(post("/api/agendamentos"), c);
            assertThat(status(r)).as(c).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(OBRIGATORIOS);
        }
        assertThat(total()).isZero();
    }

    @Test
    void recusaTextosAcimaDe200Caracteres() throws Exception {
        String longo = "a".repeat(201);
        assertThat(status(chamarJson(post("/api/agendamentos"),
                corpoAg("MEDICAO", clienteId, null, "2026-12-24", "14:00", longo, null)))).isEqualTo(400);
        assertThat(status(chamarJson(post("/api/agendamentos"),
                corpoAg("MEDICAO", clienteId, null, "2026-12-24", "14:00", ENDERECO, longo)))).isEqualTo(400);
        assertThat(total()).isZero();
    }
}
