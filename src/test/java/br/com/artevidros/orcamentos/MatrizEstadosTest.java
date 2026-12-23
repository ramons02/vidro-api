package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-15 (T005): só Enviado muda para Aprovado ou Recusado; as demais transições respondem 409. FR-005, FR-006, SC-004. */
class MatrizEstadosTest extends AcompanhamentoTesteBase {
    private static final String MSG = "Só orçamento Enviado pode ser aprovado ou recusado.";

    @Test
    void enviadoParaAprovado() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        MvcResult r = aprovarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento aprovado.");
        assertThat(corpo(r).get("dados").get("status").asString()).isEqualTo("APROVADO");
        assertThat(statusDe(id)).isEqualTo("APROVADO");
    }

    @Test
    void enviadoParaRecusado() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        MvcResult r = recusarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento recusado.");
        assertThat(corpo(r).get("dados").get("status").asString()).isEqualTo("RECUSADO");
        assertThat(statusDe(id)).isEqualTo("RECUSADO");
    }

    @Test
    void rascunhoNaoAprovaNemRecusa() throws Exception {
        long id = rascunhoDe("Ana Souza", "Janela");
        for (MvcResult r : new MvcResult[] {aprovarBruto(id), recusarBruto(id)}) {
            assertThat(status(r)).isEqualTo(409);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo(MSG);
        }
        assertThat(statusDe(id)).isEqualTo("RASCUNHO");
        assertThat(jdbc.queryForObject("SELECT decidido_em FROM orcamentos WHERE id = ?", Object.class, id)).isNull();
    }

    @Test
    void aprovadoNaoRecusaERecusadoNaoAprova() throws Exception {
        long aprovado = enviadoDe("Ana Souza", "Janela");
        aprovarBruto(aprovado);
        MvcResult r1 = recusarBruto(aprovado);
        assertThat(status(r1)).isEqualTo(409);
        assertThat(corpo(r1).get("mensagem").asString()).isEqualTo(MSG);
        assertThat(statusDe(aprovado)).isEqualTo("APROVADO");

        long recusado = enviadoDe("Bruno Lima", "Porta");
        recusarBruto(recusado);
        MvcResult r2 = aprovarBruto(recusado);
        assertThat(status(r2)).isEqualTo(409);
        assertThat(corpo(r2).get("mensagem").asString()).isEqualTo(MSG);
        assertThat(statusDe(recusado)).isEqualTo("RECUSADO");
    }

    @Test
    void orcamentoInexistenteRecebe404() throws Exception {
        for (MvcResult r : new MvcResult[] {aprovarBruto(987654321L), recusarBruto(987654321L)}) {
            assertThat(status(r)).isEqualTo(404);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento não encontrado.");
        }
    }

    @Test
    void decididoNaoVoltaParaEdicaoNemParaEnvio() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        aprovarBruto(id);
        assertThat(status(enviarBruto(id))).isEqualTo(200);
        assertThat(statusDe(id)).isEqualTo("APROVADO");
    }
}
