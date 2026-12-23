package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T013): cliente e material ativos. FR-013 e casos de borda. */
class ReferenciasAtivasTest extends OrcamentoTesteBase {
    private static final String MSG_MATERIAL = "Material inativo. Escolha outro tipo de vidro.";

    @Test
    void clienteInativoNaoServeParaNovoOrcamento() throws Exception {
        chamar(post("/api/clientes/" + clienteId + "/desativar"));
        MvcResult r = criarBruto(corpoPadrao());
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Escolha o cliente.");
    }

    @Test
    void rascunhoLigadoAClienteDesativadoAindaPodeSerSalvoComOMesmoCliente() throws Exception {
        long id = criarPadrao().get("id").asLong();
        chamar(post("/api/clientes/" + clienteId + "/desativar"));
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Novo texto", null, umItem()), 1));
        assertThat(status(r)).isEqualTo(200);
    }

    @Test
    void trocarParaClienteInativoNoRascunhoERecusado() throws Exception {
        long id = criarPadrao().get("id").asLong();
        long outro = cadastrarCliente("Outro Cliente");
        chamar(post("/api/clientes/" + outro + "/desativar"));
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(outro, "Box", null, umItem()), 1));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Escolha o cliente.");
    }

    @Test
    void materialInativoNaoServeParaNovoItem() throws Exception {
        chamar(post("/api/materiais/" + vidroId + "/inativar"));
        MvcResult r = criarBruto(corpoPadrao());
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_MATERIAL);
    }

    @Test
    void materialInativadoDepoisBloqueiaAGravacaoDoRascunho() throws Exception {
        JsonNode o = criarPadrao();
        chamar(post("/api/materiais/" + vidroId + "/inativar"));
        MvcResult r = chamarJson(put("/api/orcamentos/" + o.get("id").asLong()), comVersao(corpoPadrao(), 1));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_MATERIAL);
    }

    @Test
    void materialQueNaoEVidroEmM2ERecusado() throws Exception {
        long ferragem = cadastrarMaterial("Roldana", "FERRAGEM", "UN", "25.00");
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", null, item(ferragem, "10.0", "10.0", 1)));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_MATERIAL);
    }

    @Test
    void materialInexistenteERecusado() throws Exception {
        MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", null, item(999999L, "10.0", "10.0", 1)));
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG_MATERIAL);
    }
}
