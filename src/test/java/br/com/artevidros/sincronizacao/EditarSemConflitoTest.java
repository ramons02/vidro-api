package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T008): EDITAR_ORCAMENTO com a versão-base igual à atual. FR-008, CA-4. */
class EditarSemConflitoTest extends SincronizacaoTesteBase {

    @Test
    void aplicaSomaUmaVersaoEGravaOHorarioDaEdicao() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-60), "Antes").get("orcamentoId").asLong();
        OffsetDateTime editado = em(-10);
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, editado, null,
                dadosOrcamento("Depois")));

        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(r.get("mensagem").isNull()).isTrue();
        assertThat(r.get("versao").asInt()).isEqualTo(2);
        assertThat(descricaoDe(id)).isEqualTo("Depois");
        assertThat(editadoEmDe(id).toInstant()).isEqualTo(editado.toInstant());
    }

    @Test
    void localizaPeloIdLocalQuandoOIdOficialAindaNaoEraConhecido() throws Exception {
        UUID idLocal = UUID.randomUUID();
        long id = criarPelaFila(APARELHO_A, idLocal, em(-60), "Antes").get("orcamentoId").asLong();
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", idLocal.toString(), null, 1, em(-5), null,
                dadosOrcamento("Pelo idLocal")));
        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(descricaoDe(id)).isEqualTo("Pelo idLocal");
    }

    @Test
    void criarEEditarNoMesmoLoteAplicaAsDuas() throws Exception {
        UUID idLocal = UUID.randomUUID();
        JsonNode lote = enviarLote(APARELHO_A,
                op(UUID.randomUUID(), "CRIAR_ORCAMENTO", idLocal.toString(), null, null, em(-20), null, dadosOrcamento("Primeira")),
                op(UUID.randomUUID(), "EDITAR_ORCAMENTO", idLocal.toString(), null, 1, em(-10), null, dadosOrcamento("Segunda")));
        assertThat(lote.get(0).get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(lote.get(1).get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(descricaoDe(lote.get(0).get("orcamentoId").asLong())).isEqualTo("Segunda");
        assertThat(contar("orcamentos")).isEqualTo(1);
    }

    @Test
    void itensEditadosSaoRecalculadosNoServidor() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-60), "Antes").get("orcamentoId").asLong();
        String dados = corpoOrcamento(clienteId, "Dois vidros", null, umItem(), item(vidroId, "100.0", "100.0", 2));
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-5), null, dados));
        assertThat(r.get("orcamento").get("itens")).hasSize(2);
        assertThat(contar("orcamento_itens WHERE ativo = true")).isEqualTo(2);
    }
}
