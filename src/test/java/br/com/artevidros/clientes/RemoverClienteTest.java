package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import br.com.artevidros.business.clientes.VinculoClienteVerificador;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;

/** HU-05 (T010): remoção definitiva só sem vínculo. FR-008, FR-009, CA-6. */
class RemoverClienteTest extends ClienteTesteBase {
    @MockitoBean(name = "vinculoClienteOrcamentos")
    VinculoClienteVerificador verificador;

    @Test
    void semVinculoApagaDeFato() throws Exception {
        long id = cadastrar("Maria", "31988221010", "Betim").get("id").asLong();
        MvcResult r = chamar(delete("/api/clientes/" + id));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente removido.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isZero();
    }

    @Test
    void comVinculoRecusaComConflitoEOfereceDesativar() throws Exception {
        long id = cadastrar("Maria", "31988221010", "Betim").get("id").asLong();
        when(verificador.possuiVinculo(id)).thenReturn(true);
        MvcResult r = chamar(delete("/api/clientes/" + id));
        assertThat(status(r)).isEqualTo(409);
        assertThat(corpo(r).get("mensagem").asString())
                .isEqualTo("Este cliente tem orçamentos ou obras e não pode ser removido. Você pode desativá-lo.");
        assertThat(corpo(r).get("dados").get("podeDesativar").asBoolean()).isTrue();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM clientes", Integer.class)).isEqualTo(1);
    }

    @Test
    void inexistenteDevolve404() throws Exception {
        MvcResult r = chamar(delete("/api/clientes/999999"));
        assertThat(status(r)).isEqualTo(404);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Cliente não encontrado.");
    }
}
