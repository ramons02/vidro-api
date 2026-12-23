package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-15 (T008): orçamento assinado não pode ser recusado, mas pode ser aprovado. FR-009. */
class RecusarAssinadoTest extends AcompanhamentoTesteBase {

    @Test
    void recusarAssinadoRecebe409SemMudarNada() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        assinar(id);
        MvcResult r = recusarBruto(id);
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Orçamento assinado não pode ser recusado.");
        assertThat(statusDe(id)).isEqualTo("ENVIADO");
        assertThat(jdbc.queryForObject("SELECT decidido_em FROM orcamentos WHERE id = ?", Object.class, id)).isNull();
    }

    @Test
    void aprovarAssinadoEPermitido() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        assinar(id);
        MvcResult r = aprovarBruto(id);
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("assinado").asBoolean()).isTrue();
        assertThat(statusDe(id)).isEqualTo("APROVADO");
    }

    @Test
    void naoAssinadoPodeSerRecusado() throws Exception {
        long id = enviadoDe("Ana Souza", "Janela");
        assertThat(status(recusarBruto(id))).isEqualTo(200);
    }
}
