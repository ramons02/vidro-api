package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;

/** HU-18 (T006): leitura da guia conforme a situação do orçamento. FR-001. */
class GuiaObraControllerTest extends GuiaObraTesteBase {

    @Test
    void aprovadoRecebe200() throws Exception {
        long id = comEsquadria();
        var r = guiaBruta(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Guia carregada.");
        assertThat(corpo(r).get("sucesso").asBoolean()).isTrue();
    }

    @Test
    void rascunhoEEnviadoRecebem422SemCriarEtapas() throws Exception {
        long rascunho = criar(corpoOrcamento(clienteId, "Rascunho", null, umItem())).get("id").asLong();
        var r = guiaBruta(rascunho);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A guia só existe para orçamento Aprovado.");
        long enviado = criar(corpoOrcamento(clienteId, "Enviado", null, umItem())).get("id").asLong();
        enviar(enviado);
        assertThat(status(guiaBruta(enviado))).isEqualTo(422);
        assertThat(etapasIds(rascunho)).isEmpty();
        assertThat(etapasIds(enviado)).isEmpty();
    }

    @Test
    void recusadoRecebe422() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Recusado", null, umItem())).get("id").asLong();
        enviar(id);
        chamar(post("/api/orcamentos/" + id + "/recusar"));
        assertThat(status(guiaBruta(id))).isEqualTo(422);
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        var r = guiaBruta(987654L);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void marcarEEntregarEmOrcamentoNaoAprovadoRecebe422() throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Rascunho", null, umItem())).get("id").asLong();
        assertThat(status(marcarBruto(id, 1L, true))).isEqualTo(422);
        assertThat(status(entregarBruto(id))).isEqualTo(422);
        assertThat(totalEntregas(id)).isZero();
    }
}
