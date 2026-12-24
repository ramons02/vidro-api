package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T066): CRIAR_CLIENTE idempotente por idLocal e reapontamento nos orçamentos da fila. FR-026. */
class CriarClienteTest extends SincronizacaoTesteBase {

    private String criarCliente(UUID chave, UUID idLocal, String nome) {
        return op(chave, "CRIAR_CLIENTE", idLocal.toString(), null, null, em(-5), null,
                "{\"nome\":\"" + nome + "\",\"telefone\":\"(31) 99999-0000\",\"endereco\":\"Rua Exemplo, 10\","
                        + "\"cidade\":\"Cidade Exemplo\"}");
    }

    @Test
    void criaOClienteEDevolveOIdOficial() throws Exception {
        UUID idLocal = UUID.randomUUID();
        int antes = contar("clientes");
        JsonNode r = enviarUma(APARELHO_A, criarCliente(UUID.randomUUID(), idLocal, "Maria da Fila"));
        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA");
        long id = r.get("clienteId").asLong();
        assertThat(jdbc.queryForObject("SELECT id_local FROM clientes WHERE id = ?", UUID.class, id)).isEqualTo(idLocal);
        assertThat(jdbc.queryForObject("SELECT cidade FROM clientes WHERE id = ?", String.class, id)).isEqualTo("Cidade Exemplo");
        assertThat(contar("clientes")).isEqualTo(antes + 1);
    }

    @Test
    void mesmoIdLocalComOutraChaveNaoDuplica() throws Exception {
        UUID idLocal = UUID.randomUUID();
        JsonNode primeira = enviarUma(APARELHO_A, criarCliente(UUID.randomUUID(), idLocal, "Maria da Fila"));
        int depois = contar("clientes");
        JsonNode segunda = enviarUma(APARELHO_B, criarCliente(UUID.randomUUID(), idLocal, "Maria da Fila"));
        assertThat(segunda.get("clienteId").asLong()).isEqualTo(primeira.get("clienteId").asLong());
        assertThat(contar("clientes")).isEqualTo(depois);
    }

    @Test
    void reenvioDaMesmaChaveDevolveARespostaGuardada() throws Exception {
        String operacao = criarCliente(UUID.randomUUID(), UUID.randomUUID(), "Maria da Fila");
        JsonNode primeira = enviarUma(APARELHO_A, operacao);
        assertThat(enviarUma(APARELHO_A, operacao)).isEqualTo(primeira);
    }

    @Test
    void clienteInvalidoEhRejeitado() throws Exception {
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_CLIENTE", UUID.randomUUID().toString(), null, null,
                em(-1), null, "{\"nome\":\"\"}"));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isNotBlank();
    }

    @Test
    void orcamentoDaFilaApontaParaOClienteCriadoAntesDele() throws Exception {
        UUID clienteLocal = UUID.randomUUID();
        JsonNode lote = enviarLote(APARELHO_A, criarCliente(UUID.randomUUID(), clienteLocal, "Cliente Novo"),
                CriarOrcamentoTest.comClienteLocal(op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null,
                        null, em(-2), null, corpoOrcamento(null, "Obra do cliente novo", null, umItem())), clienteLocal));
        assertThat(lote.get(1).get("orcamento").get("clienteId").asLong()).isEqualTo(lote.get(0).get("clienteId").asLong());
    }

    @Test
    void clienteIdLocalDesconhecidoRejeitaOOrcamento() throws Exception {
        JsonNode r = enviarUma(APARELHO_A, CriarOrcamentoTest.comClienteLocal(op(UUID.randomUUID(), "CRIAR_ORCAMENTO",
                UUID.randomUUID().toString(), null, null, em(-2), null, corpoOrcamento(null, "Sem cliente", null, umItem())),
                UUID.randomUUID()));
        assertThat(r.get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(r.get("mensagem").asString()).isEqualTo("Cliente não encontrado.");
    }
}
