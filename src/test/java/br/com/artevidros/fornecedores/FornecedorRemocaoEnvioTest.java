package br.com.artevidros.fornecedores;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.projetotempera.TemperaTesteBase;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-21 (T010): fornecedor com envio de têmpera registrado (HU-16) está em uso, mesmo sem material. FR-006, SC-002. */
class FornecedorRemocaoEnvioTest extends TemperaTesteBase {

    @Test
    void envioDeTemperaContaComoUsoEBloqueiaARemocao() throws Exception {
        long f = fornecedor("Vidros BH Têmpera", "(31) 90000-0000");
        vincular(vidroId, f);
        long orcamento = aprovado(itemAvulso());
        assertThat(status(enviarTemperaBruto(orcamento, String.valueOf(f), "PDF"))).isEqualTo(201);
        // desfaz o vínculo com o material: só o envio mantém o fornecedor em uso
        vincular(vidroId, null);
        MvcResult r = chamar(delete("/api/fornecedores/" + f));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("dados").get("podeInativar").asBoolean()).isTrue();
        assertThat(corpo(r).get("dados").get("usos").asInt()).isEqualTo(1);
        assertThat(corpo(chamar(get("/api/fornecedores/" + f))).get("dados").get("emUso").asBoolean()).isTrue();
    }

    @Test
    void chaveEstrangeiraDoEnvioImpedeApagarOFornecedorNoBanco() throws Exception {
        long f = fornecedor("Vidros BH Têmpera", "(31) 90000-0000");
        vincular(vidroId, f);
        long orcamento = aprovado(itemAvulso());
        enviarTemperaBruto(orcamento, String.valueOf(f), "PDF");
        vincular(vidroId, null);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update("DELETE FROM fornecedores WHERE id = ?", f))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }
}
