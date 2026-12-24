package br.com.artevidros.resumofiscal;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.web.servlet.MvcResult;

/** HU-29 (T008): documento, endereço e conteúdo do PDF nunca aparecem em log. FR-013, SC-004. */
@ExtendWith(OutputCaptureExtension.class)
class SemDadosEmLogTest extends ResumoFiscalTesteBase {

    @Test
    void nenhumDadoDoClienteNoLogNemNoErro(CapturedOutput saida) throws Exception {
        completarCliente(clienteId, CPF);
        long id = aprovadoDoCliente();
        resumo(id); // falta a data de conclusão: 422
        concluir(id, HOJE);
        MvcResult r = resumo(id);
        assertThat(status(r)).isEqualTo(200);
        String log = saida.getAll();
        assertThat(log).doesNotContain(CPF, "529.982.247-25", "Rua Secreta", "Bairro Secreto", "30123456", "123-A");
    }
}
