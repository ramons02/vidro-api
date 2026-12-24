package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T016): salvar rascunho com controle de versão. FR-005, FR-015, CA-5, D7. */
class SalvarRascunhoTest extends OrcamentoTesteBase {

    @Test
    void salvaEIncrementaAVersao() throws Exception {
        JsonNode o = criarPadrao();
        long id = o.get("id").asLong();
        String novo = corpoOrcamento(clienteId, "Box de vidro temperado", "\"percentualInstalacao\":\"10.00\"", umItem());
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(novo, 1));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento salvo.");
        JsonNode s = corpo(r).get("dados");
        assertThat(s.get("versao").asInt()).isEqualTo(2);
        assertThat(s.get("descricao").asString()).isEqualTo("Box de vidro temperado");
        assertThat(s.get("valorInstalacao").asString()).isEqualTo("86.64");
        assertThat(s.get("numero").asInt()).isEqualTo(o.get("numero").asInt());
        assertThat(s.get("idLocal").asString()).isEqualTo(o.get("idLocal").asString());
    }

    @Test
    void versaoDesatualizadaRecebe409ComOOrcamentoAtual() throws Exception {
        long id = criarPadrao().get("id").asLong();
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "B", null, umItem()), 1))))
                .isEqualTo(200);
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "C", null, umItem()), 1));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O orçamento foi alterado em outro aparelho.");
        JsonNode atual = corpo(r).get("dados");
        assertThat(atual.get("versao").asInt()).isEqualTo(2);
        assertThat(atual.get("descricao").asString()).isEqualTo("B");
        // reenviando sobre a versão atual (a última alteração vale), passa
        assertThat(status(chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "C", null, umItem()), 2))))
                .isEqualTo(200);
    }

    @Test
    void semVersaoRecebe400() throws Exception {
        long id = criarPadrao().get("id").asLong();
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), corpoOrcamento(clienteId, "B", null, umItem()));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe a versão do orçamento.");
    }

    @Test
    void idInexistenteRecebe404() throws Exception {
        MvcResult r = chamarJson(put("/api/orcamentos/999999"), comVersao(corpoPadrao(), 1));
        assertThat(status(r)).isEqualTo(404);
    }

    @Test
    void validacoesDoPostValemNoPut() throws Exception {
        long id = criarPadrao().get("id").asLong();
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, " ", null, umItem()), 1));
        assertThat(status(r)).isEqualTo(400);
        assertThat(jdbc.queryForObject("SELECT versao FROM orcamentos WHERE id = ?", Integer.class, id)).isEqualTo(1);
    }

    @Test
    void falhaNaGravacaoNaoGravaNada() throws Exception {
        long id = criarPadrao().get("id").asLong();
        String ruim = "{\"tipo\":\"VIDRO\",\"materialId\":999999,\"larguraCm\":\"10.0\",\"alturaCm\":\"10.0\",\"quantidade\":1}";
        MvcResult r = chamarJson(put("/api/orcamentos/" + id), comVersao(corpoOrcamento(clienteId, "Mudou", null, ruim), 1));
        assertThat(status(r)).isEqualTo(422);
        assertThat(ler(jdbc.queryForObject("SELECT descricao_cif FROM orcamentos WHERE id = ?", String.class, id)))
                .isEqualTo("Box de banheiro");
    }
}
