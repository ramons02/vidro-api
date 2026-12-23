package br.com.artevidros.clientes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import br.com.artevidros.business.clientes.HistoricoClienteFonte;
import br.com.artevidros.business.clientes.HistoricoItemDTO;
import br.com.artevidros.business.clientes.TipoHistorico;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-05 (T011): histórico montado por contrato. FR-006, FR-007, CA-5. */
class HistoricoClienteTest extends ClienteTesteBase {
    @MockitoBean(name = "historicoClienteOrcamentos")
    HistoricoClienteFonte fonte;

    @Test
    void juntaAsFontesEOrdenaPorDataDecrescente() throws Exception {
        long id = cadastrar("Maria", null, null).get("id").asLong();
        when(fonte.itens(id)).thenReturn(List.of(
                new HistoricoItemDTO(TipoHistorico.ORCAMENTO, 1L, "Box de banheiro", "Aprovado", new BigDecimal("1850"),
                        OffsetDateTime.parse("2026-12-10T09:30:00-03:00")),
                new HistoricoItemDTO(TipoHistorico.OBRA, 2L, "Janelas", "Em andamento", null,
                        OffsetDateTime.parse("2026-12-20T09:30:00-03:00"))));
        MvcResult r = chamar(get("/api/clientes/" + id + "/historico"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Histórico do cliente.");
        JsonNode itens = corpo(r).get("dados");
        assertThat(itens).hasSize(2);
        assertThat(itens.get(0).get("tipo").asString()).isEqualTo("OBRA");
        assertThat(itens.get(0).get("valor").isNull()).isTrue();
        assertThat(itens.get(1).get("tipo").asString()).isEqualTo("ORCAMENTO");
        assertThat(itens.get(1).get("valor").isString()).isTrue();
        assertThat(itens.get(1).get("valor").asString()).isEqualTo("1850.00");
    }

    @Test
    void semRegistrosDevolveListaVazia() throws Exception {
        long id = cadastrar("Maria", null, null).get("id").asLong();
        MvcResult r = chamar(get("/api/clientes/" + id + "/historico"));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados")).isEmpty();
    }

    @Test
    void clienteInexistenteDevolve404() throws Exception {
        assertThat(status(chamar(get("/api/clientes/999999/historico")))).isEqualTo(404);
    }
}
