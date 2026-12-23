package br.com.artevidros.assinatura;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.business.propostas.assinatura.IAssinaturaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** HU-14 (T009): assinar não muda o status; o serviço informa se há assinatura para a HU-15. FR-007, FR-012. */
class StatusInalteradoTest extends AssinaturaTesteBase {
    @Autowired
    IAssinaturaService service;

    @Test
    void statusContinuaEnviado() throws Exception {
        long id = orcamentoEnviado();
        assinar(id);
        assertThat(jdbc.queryForObject("SELECT status FROM orcamentos WHERE id = ?", String.class, id)).isEqualTo("ENVIADO");
    }

    @Test
    void existeParaRespondeDepoisDeAssinar() throws Exception {
        long id = orcamentoEnviado();
        assertThat(service.existePara(id)).isFalse();
        assinar(id);
        assertThat(service.existePara(id)).isTrue();
        assertThat(service.existePara(id + 1000)).isFalse();
    }
}
