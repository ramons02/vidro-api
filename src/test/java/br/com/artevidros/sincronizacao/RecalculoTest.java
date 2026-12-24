package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-22 (T013): o total é recalculado no servidor com BigDecimal e os preços atuais. FR-019, SC-007. */
class RecalculoTest extends SincronizacaoTesteBase {

    @Test
    void totalVemDoServidorComArredondamentoDeDinheiro() throws Exception {
        // 120 x 190 cm = 2,28 m2 a R$ 380,00 = 866,40; instalação de 15% = 129,96; total 996,36
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-5), "996.36", dadosOrcamento("Conta")));
        assertThat(r.get("valorTotal").asString()).isEqualTo("996.36");
        assertThat(r.get("totalMudou").asBoolean()).isFalse();
        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA");
    }

    @Test
    void totalDiferenteDaPreviaAvisaORecalculo() throws Exception {
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-5), "100.00", dadosOrcamento("Prévia errada")));
        assertThat(r.get("totalMudou").asBoolean()).isTrue();
        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA_COM_AVISO");
        assertThat(r.get("mensagem").asString()).isEqualTo("O valor foi recalculado com os preços atuais.");
        assertThat(r.get("valorTotal").asString()).isEqualTo("996.36");
    }

    @Test
    void precoDoMaterialQueMudouRecalculaNaEdicao() throws Exception {
        long id = criarPelaFila(APARELHO_A, UUID.randomUUID(), em(-60), "Original").get("orcamentoId").asLong();
        jdbc.update("UPDATE materiais SET preco = 400.00 WHERE id = ?", vidroId);
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "EDITAR_ORCAMENTO", null, id, 1, em(-5), "996.36",
                dadosOrcamento("Original")));
        // 2,28 m2 a R$ 400,00 = 912,00; instalação de 15% = 136,80; total 1048,80
        assertThat(r.get("valorTotal").asString()).isEqualTo("1048.80");
        assertThat(r.get("totalMudou").asBoolean()).isTrue();
        assertThat(r.get("resultado").asString()).isEqualTo("APLICADA_COM_AVISO");
    }

    @Test
    void valorEnviadoPeloAparelhoNoItemNaoEhConfiavel() throws Exception {
        String item = "{\"tipo\":\"VIDRO\",\"materialId\":" + vidroId + ",\"larguraCm\":\"120.0\",\"alturaCm\":\"190.0\","
                + "\"quantidade\":1,\"valorItem\":\"1.00\",\"areaM2\":\"99\"}";
        JsonNode r = enviarUma(APARELHO_A, op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null,
                em(-5), null, corpoOrcamento(clienteId, "Valor falso", null, item)));
        assertThat(r.get("valorTotal").asString()).isEqualTo("996.36");
    }
}
