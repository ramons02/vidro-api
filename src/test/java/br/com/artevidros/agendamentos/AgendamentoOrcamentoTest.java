package br.com.artevidros.agendamentos;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-20 (T006): instalação só com orçamento Aprovado; medição com orçamento em qualquer situação. FR-003. */
class AgendamentoOrcamentoTest extends AgendamentoTesteBase {

    private long rascunho() throws Exception {
        return criar(corpoOrcamento(clienteId, "Box", null, umItem())).get("id").asLong();
    }

    @Test
    void instalacaoComOrcamentoAprovadoEAceita() throws Exception {
        long orc = aprovadoReferencia();
        assertThat(status(criarBruto("INSTALACAO", clienteId, orc, "2026-12-24", "08:30"))).isEqualTo(201);
    }

    @Test
    void instalacaoComOrcamentoNaoAprovadoERecusada() throws Exception {
        long orc = rascunho();
        MvcResult r = criarBruto("INSTALACAO", clienteId, orc, "2026-12-24", "08:30");
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Instalação só pode ser ligada a orçamento Aprovado.");
        assertThat(total()).isZero();
    }

    @Test
    void instalacaoSemOrcamentoEAceita() throws Exception {
        assertThat(status(criarBruto("INSTALACAO", clienteId, null, "2026-12-24", "08:30"))).isEqualTo(201);
    }

    @Test
    void medicaoAceitaOrcamentoEmQualquerSituacao() throws Exception {
        long orc = rascunho();
        assertThat(status(criarBruto("MEDICAO", clienteId, orc, "2026-12-24", "08:30"))).isEqualTo(201);
        chamar(post("/api/orcamentos/" + orc + "/recusar"));
        long aprovado = aprovadoReferencia();
        assertThat(status(criarBruto("MEDICAO", clienteId, aprovado, "2026-12-24", "09:30"))).isEqualTo(201);
    }

    @Test
    void trocarParaInstalacaoComOrcamentoNaoAprovadoERecusadoNaEdicao() throws Exception {
        long orc = rascunho();
        long id = corpo(criarBruto("MEDICAO", clienteId, orc, "2026-12-24", "08:30")).get("dados").get("id").asLong();
        MvcResult r = editarBruto(id, corpoAg("INSTALACAO", clienteId, orc, "2026-12-24", "08:30", ENDERECO, null));
        assertThat(status(r)).isEqualTo(422);
    }
}
