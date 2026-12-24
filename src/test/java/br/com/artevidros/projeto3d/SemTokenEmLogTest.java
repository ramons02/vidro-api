package br.com.artevidros.projeto3d;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** HU-28 (T017): o token não aparece nos registros da API. FR-016. */
@ExtendWith(OutputCaptureExtension.class)
class SemTokenEmLogTest extends Projeto3dTesteBase {

    @Test
    void tokenNaoVaiParaOLog(CapturedOutput saida) throws Exception {
        long id = orcamentoMisto();
        link(id);
        String token = tokenVigente(id);
        publico(token);
        qrcode(id, null);
        pdfBruto(id);
        desativar(id);
        publico(token);
        String invalido = "Z".repeat(43);
        publico(invalido);
        publico("curto-demais");
        String log = saida.getAll();
        assertThat(log).doesNotContain(token).doesNotContain(invalido).doesNotContain("curto-demais");
        assertThat(log).doesNotContain("Maria Fernandes").doesNotContain("31988221010");
    }
}
