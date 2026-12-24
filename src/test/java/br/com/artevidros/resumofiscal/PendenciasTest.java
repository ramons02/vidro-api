package br.com.artevidros.resumofiscal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-29 (T005): situação, pendências e autorização do GET do resumo. FR-005, FR-006, FR-012, CA-5, CA-6. */
class PendenciasTest extends ResumoFiscalTesteBase {

    @Test
    void naoAprovadoRecebe422() throws Exception {
        long rascunho = rascunhoDe("Cliente A", "Box");
        long enviado = enviadoDe("Cliente B", "Box");
        for (long id : new long[] {rascunho, enviado}) {
            MvcResult r = resumo(id);
            assertThat(status(r)).isEqualTo(422);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O resumo só pode ser gerado para orçamento aprovado.");
        }
    }

    @Test
    void inexistenteRecebe404() throws Exception {
        MvcResult r = resumo(999999);
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
    }

    @Test
    void listaTudoOQueFaltaESemArquivo() throws Exception {
        long id = aprovadoDoCliente();
        jdbc.update("DELETE FROM dados_vidracaria");
        MvcResult r = resumo(id);
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Complete os dados antes de gerar o resumo.");
        assertThat(r.getResponse().getContentType()).doesNotContain("pdf");
        StringBuilder campos = new StringBuilder();
        for (JsonNode e : corpo(r).get("erros")) {
            campos.append(e.get("campo").asString()).append(';');
        }
        assertThat(campos.toString()).contains("cliente.documento", "cliente.numero", "cliente.bairro", "cliente.uf",
                "cliente.cep", "vidracaria", "dataConclusao");
    }

    @Test
    void completoGeraOPdfSemCacheComNomeDoArquivo() throws Exception {
        completarCliente(clienteId, CPF);
        long id = aprovadoDoCliente();
        assertThat(status(concluir(id, HOJE))).isEqualTo(200);
        MvcResult r = resumo(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(r.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
        assertThat(r.getResponse().getHeader("Content-Disposition")).contains("attachment")
                .contains("resumo-fiscal-0001.pdf");
        assertThat(new String(r.getResponse().getContentAsByteArray(), 0, 5, java.nio.charset.StandardCharsets.US_ASCII))
                .isEqualTo("%PDF-");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM orcamentos WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void documentoCorrigidoParaCnpjDepoisDaAprovacaoSaiComoSolicitada() throws Exception {
        completarCliente(clienteId, CPF);
        long id = aprovadoDoCliente();
        nota(id, "{\"solicitarNf\":false}");
        assertThat(status(concluir(id, HOJE))).isEqualTo(200);
        completarCliente(clienteId, CNPJ);
        MvcResult r = resumo(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(ResumoPdfTest.texto(r.getResponse().getContentAsByteArray())).contains("Solicitada")
                .doesNotContain("Não solicitada");
    }

    @Test
    void sessaoRestritaRecebe403() throws Exception {
        var r = mvc.perform(get("/api/orcamentos/1/resumo-fiscal").header("Authorization", "Bearer " + tokenRestrito()))
                .andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
        var anonimo = mvc.perform(get("/api/orcamentos/1/resumo-fiscal")).andReturn();
        assertThat(anonimo.getResponse().getStatus()).isIn(401, 403);
    }
}
