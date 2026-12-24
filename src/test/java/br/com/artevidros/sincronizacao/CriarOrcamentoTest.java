package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T006): CRIAR_ORCAMENTO pela fila. FR-008, FR-020, CA-4. */
class CriarOrcamentoTest extends SincronizacaoTesteBase {

    @Test
    void criaComNumeroOficialVersaoUmEIdLocal() throws Exception {
        UUID idLocal = UUID.randomUUID();
        JsonNode r = criarPelaFila(APARELHO_A, idLocal, em(-10), "Box do banheiro");

        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(r.get("numeroFormatado").asString()).isEqualTo("#0001");
        assertThat(r.get("versao").asInt()).isEqualTo(1);
        assertThat(r.get("orcamento").get("idLocal").asString()).isEqualTo(idLocal.toString());
        long id = r.get("orcamentoId").asLong();
        assertThat(jdbc.queryForObject("SELECT id_local FROM orcamentos WHERE id = ?", UUID.class, id)).isEqualTo(idLocal);
        assertThat(contar("orcamento_itens")).isEqualTo(1);
    }

    @Test
    void horarioDaEdicaoDoAparelhoFicaGravado() throws Exception {
        OffsetDateTime editado = em(-45);
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), editado, "Janela").get("orcamentoId").asLong();
        assertThat(editadoEmDe(id).toInstant()).isEqualTo(editado.toInstant());
    }

    @Test
    void semIdLocalUsaAChaveDaOperacao() throws Exception {
        UUID chave = UUID.randomUUID();
        JsonNode r = enviarUma(APARELHO_A, op(chave, "CRIAR_ORCAMENTO", null, null, null, em(-1), null,
                dadosOrcamento("Sem id local").replaceFirst("\"idLocal\":\"[^\"]+\",", "")));
        assertThat(r.get("orcamento").get("idLocal").asString()).isEqualTo(chave.toString());
    }

    @Test
    void numerosSaoSequenciaisNaOrdemDoLote() throws Exception {
        JsonNode lote = enviarLote(APARELHO_A,
                op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-3), null, dadosOrcamento("Um")),
                op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-2), null, dadosOrcamento("Dois")));
        assertThat(lote.get(0).get("numeroFormatado").asString()).isEqualTo("#0001");
        assertThat(lote.get(1).get("numeroFormatado").asString()).isEqualTo("#0002");
    }

    @Test
    void idLocalJaExistenteDevolveOMesmoOrcamentoSemNumeroNovo() throws Exception {
        UUID idLocal = UUID.randomUUID();
        long primeiro = criarPelaFila(APARELHO_A, idLocal, em(-5), "Mesa").get("orcamentoId").asLong();
        JsonNode outra = criarPelaFila(APARELHO_A, idLocal, em(-4), "Mesa");
        assertThat(outra.get("orcamentoId").asLong()).isEqualTo(primeiro);
        assertThat(contar("orcamentos")).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT last_value FROM orcamento_numero_seq", Long.class)).isEqualTo(1L);
    }

    @Test
    void clienteCriadoNaMesmaFilaEhApontadoPeloIdLocal() throws Exception {
        UUID clienteLocal = UUID.randomUUID();
        JsonNode lote = enviarLote(APARELHO_A,
                op(UUID.randomUUID(), "CRIAR_CLIENTE", clienteLocal.toString(), null, null, em(-3), null,
                        "{\"nome\":\"Cliente da Fila\",\"cidade\":\"Cidade Exemplo\"}"),
                comClienteLocal(op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-2), null,
                        corpoOrcamento(null, "Para o cliente novo", null, umItem())), clienteLocal));
        long clienteOficial = lote.get(0).get("clienteId").asLong();
        assertThat(lote.get(1).get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(lote.get(1).get("orcamento").get("clienteId").asLong()).isEqualTo(clienteOficial);
    }

    static String comClienteLocal(String operacao, UUID clienteLocal) {
        return operacao.replaceFirst("\\{", "{\"clienteIdLocal\":\"" + clienteLocal + "\",");
    }
}
