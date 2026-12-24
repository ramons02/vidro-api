package br.com.artevidros.resumofiscal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-29 (T001): marcação do pedido de nota. FR-001, FR-002, FR-004, CA-1 a CA-4. */
class SolicitarNfTest extends ResumoFiscalTesteBase {

    @Test
    void definirOClienteMarcaOCampoEEscolhaExplicitaVale() throws Exception {
        completarCliente(clienteId, CPF);
        long marcado = criar(corpoOrcamento(clienteId, "A", null, umItem())).get("id").asLong();
        assertThat(solicitarNf(marcado)).isTrue();
        long desmarcado = criar(corpoOrcamento(clienteId, "B", "\"solicitarNf\":false", umItem())).get("id").asLong();
        assertThat(solicitarNf(desmarcado)).isFalse();
    }

    @Test
    void clienteSemDocumentoTambemMarca() throws Exception {
        long id = criar(corpoPadrao()).get("id").asLong();
        assertThat(solicitarNf(id)).isTrue();
    }

    @Test
    void cnpjFicaSempreMarcadoMesmoComFalso() throws Exception {
        completarCliente(clienteId, CNPJ);
        long id = criar(corpoOrcamento(clienteId, "A", "\"solicitarNf\":false", umItem())).get("id").asLong();
        assertThat(solicitarNf(id)).isTrue();
        MvcResult r = nota(id, "{\"solicitarNf\":false}");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString())
                .isEqualTo("Para clientes PJ (CNPJ), a emissão de nota fiscal é obrigatória para MEI.");
        assertThat(solicitarNf(id)).isTrue();
    }

    @Test
    void trocarOClienteSemEscolhaMarcaECnpjForcaNoSalvamento() throws Exception {
        completarCliente(clienteId, CPF);
        var criado = criar(corpoOrcamento(clienteId, "A", "\"solicitarNf\":false", umItem()));
        long id = criado.get("id").asLong();
        assertThat(solicitarNf(id)).isFalse();
        // salvar sem trocar o cliente e sem escolha mantém o valor
        String corpo = corpoOrcamento(clienteId, "A2", null, umItem()).replaceFirst("\"idLocal\":\"[^\"]*\",", "");
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(corpo, criado.get("versao").asInt()))))
                .isEqualTo(200);
        assertThat(solicitarNf(id)).isFalse();
        // trocar para um cliente PJ, mesmo pedindo falso, deixa marcado
        long pj = cadastrarCliente("Empresa PJ");
        completarCliente(pj, CNPJ);
        String troca = corpoOrcamento(pj, "A3", "\"solicitarNf\":false", umItem()).replaceFirst("\"idLocal\":\"[^\"]*\",", "");
        int versao = jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id);
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(troca, versao)))).isEqualTo(200);
        assertThat(solicitarNf(id)).isTrue();
        // trocar de volta para o CPF sem escolha explícita também marca
        long outro = cadastrarCliente("Outro CPF");
        String voltar = corpoOrcamento(outro, "A4", null, umItem()).replaceFirst("\"idLocal\":\"[^\"]*\",", "");
        versao = jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id);
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(voltar, versao)))).isEqualTo(200);
        assertThat(solicitarNf(id)).isTrue();
    }

    @Test
    void desmarcarClienteCpfEmQualquerSituacaoMenosRecusadoSemMudarValores() throws Exception {
        completarCliente(clienteId, CPF);
        long id = aprovadoDoCliente();
        String total = jdbc.queryForObject("SELECT valor_total::text FROM orcamentos WHERE id = ?", String.class, id);
        int versao = jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id);
        MvcResult r = nota(id, "{\"solicitarNf\":false}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Solicitação de nota salva.");
        assertThat(corpo(r).get("dados").get("solicitarNf").asBoolean()).isFalse();
        assertThat(solicitarNf(id)).isFalse();
        assertThat(jdbc.queryForObject("SELECT valor_total::text FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo(total);
        assertThat(jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id)).isEqualTo(versao);
        assertThat(status(nota(id, "{\"solicitarNf\":true}"))).isEqualTo(200);
        assertThat(solicitarNf(id)).isTrue();
    }

    @Test
    void recusadoRecebe409InexistenteRecebe404ESemCampoRecebe400() throws Exception {
        long recusado = enviadoDe("Cliente R", "Box");
        assertThat(status(recusarBruto(recusado))).isEqualTo(200);
        MvcResult r = nota(recusado, "{\"solicitarNf\":false}");
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento recusado não pode ser alterado.");
        MvcResult nao = nota(999999, "{\"solicitarNf\":true}");
        assertThat(status(nao)).isEqualTo(404);
        assertThat(corpo(nao).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
        long id = criar(corpoPadrao()).get("id").asLong();
        assertThat(status(nota(id, "{}"))).isEqualTo(400);
    }

    @Test
    void sessaoRestritaRecebe403() throws Exception {
        var r = mvc.perform(put("/api/orcamentos/1/nota").contentType("application/json").content("{\"solicitarNf\":true}")
                .header("Authorization", "Bearer " + tokenRestrito())).andReturn();
        assertThat(r.getResponse().getStatus()).isEqualTo(403);
    }
}
