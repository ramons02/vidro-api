package br.com.artevidros.guiaobra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import br.com.artevidros.assinatura.ImagensTeste;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-18 (T007): assinatura de entrega válida, com pendência e com imagem inválida. CA-5 e FR-006. */
class EntregaTest extends GuiaObraTesteBase {

    @Test
    void assinaturaValidaComTudoConcluidoRecebe201() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        assertThat(guia(id).get("podeAssinar").asBoolean()).isTrue();
        var r = entregarBruto(id);
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Entrega registrada.");
        JsonNode d = corpo(r).get("dados");
        assertThat(d.get("assinadoEm").asString()).isNotBlank();
        assertThat(d.get("usuario").asString()).isEqualTo("Usuário Teste");
        assertThat(totalEntregas(id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT usuario_id FROM entregas_obra WHERE orcamento_id = ?", Long.class, id)).isNotNull();
    }

    @Test
    void guiaMostraAEntregaEBloqueiaNovaAssinatura() throws Exception {
        long id = soVidro();
        guia(id);
        concluirTudo(id);
        entregarBruto(id);
        JsonNode g = guia(id);
        assertThat(g.get("entrega").get("usuario").asString()).isEqualTo("Usuário Teste");
        assertThat(g.get("entrega").get("assinadoEm").asString()).isNotBlank();
        assertThat(g.get("podeAssinar").asBoolean()).isFalse();
    }

    @Test
    void vidroComNoveEtapasConcluidasPodeAssinar() throws Exception {
        long id = soVidro();
        guia(id);
        concluirTudo(id);
        assertThat(status(entregarBruto(id))).isEqualTo(201);
    }

    @Test
    void comEtapaPendenteRecebe422() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        marcarBruto(id, etapasIds(id).get(3), false);
        var r = entregarBruto(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Conclua todas as etapas antes de assinar.");
        assertThat(totalEntregas(id)).isZero();
    }

    @Test
    void semAbrirAGuiaAindaHaPendencia() throws Exception {
        long id = comEsquadria();
        assertThat(status(entregarBruto(id))).isEqualTo(422);
        assertThat(totalEntregas(id)).isZero();
    }

    @Test
    void imagemInvalidaRecebe400() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        for (byte[] ruim : new byte[][] {ImagensTeste.pesada(), "nao e png".getBytes(), ImagensTeste.transparente(100, 50), new byte[0]}) {
            var r = entregarBruto(id, ruim);
            if (ruim.length > 512 * 1024) {
                // acima de 1 MiB em base64, o limite de corpo recusa antes do validador
                assertThat(status(r)).isEqualTo(413);
                continue;
            }
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Assinatura inválida.");
        }
        assertThat(status(chamarJson(post("/api/guia-obra/" + id + "/entrega"), "{}"))).isEqualTo(400);
        assertThat(status(chamarJson(post("/api/guia-obra/" + id + "/entrega"), "{\"assinaturaPng\":\"@@@\"}"))).isEqualTo(400);
        assertThat(totalEntregas(id)).isZero();
    }

    @Test
    void assinaturaRegistradaPodeSerBaixada() throws Exception {
        long id = comEsquadria();
        guia(id);
        concluirTudo(id);
        byte[] png = ImagensTeste.traco();
        entregarBruto(id, png);
        var r = assinaturaBruta(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("image/png");
        assertThat(r.getResponse().getContentAsByteArray()).isEqualTo(png);
    }

    @Test
    void assinaturaInexistenteRecebe404() throws Exception {
        long id = comEsquadria();
        var r = assinaturaBruta(id);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Entrega não registrada.");
    }
}
