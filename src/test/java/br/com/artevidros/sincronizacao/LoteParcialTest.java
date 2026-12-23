package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-22 (T014): uma operação rejeitada não desfaz as demais; limite de 50 por chamada. FR-009. */
class LoteParcialTest extends SincronizacaoTesteBase {

    @Test
    void operacaoRejeitadaNaoDesfazAsOutras() throws Exception {
        JsonNode lote = enviarLote(APARELHO_A,
                op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-3), null, dadosOrcamento("Boa 1")),
                op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-2), null,
                        corpoOrcamento(987654L, "Cliente inexistente", null, umItem())),
                op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-1), null, dadosOrcamento("Boa 2")));

        assertThat(lote.get(0).get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(lote.get(1).get("resultado").asString()).isEqualTo("REJEITADA");
        assertThat(lote.get(2).get("resultado").asString()).isEqualTo("APLICADA");
        assertThat(contar("orcamentos")).isEqualTo(2);
    }

    @Test
    void respostasVoltamNaMesmaOrdemDasOperacoes() throws Exception {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        JsonNode lote = enviarLote(APARELHO_A,
                op(a, "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-3), null, dadosOrcamento("A")),
                op(b, "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-2), null, dadosOrcamento("B")));
        assertThat(lote.get(0).get("chave").asString()).isEqualTo(a.toString());
        assertThat(lote.get(1).get("chave").asString()).isEqualTo(b.toString());
    }

    @Test
    void cinquentaOperacoesPassamECinquentaEUmaNao() throws Exception {
        List<String> ops = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            ops.add(op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-100 + i), null,
                    dadosOrcamento("Lote " + i)));
        }
        assertThat(status(enviarBrutoLote(APARELHO_A, ops.toArray(new String[0])))).isEqualTo(200);
        assertThat(contar("orcamentos")).isEqualTo(50);

        ops.add(op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-1), null, dadosOrcamento("Extra")));
        MvcResult r = enviarBrutoLote(APARELHO_A, ops.toArray(new String[0]));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Pedido de sincronização inválido.");
        assertThat(contar("orcamentos")).isEqualTo(50);
    }

    @Test
    void pedidoInvalidoEhRecusadoInteiroSemAplicarNada() throws Exception {
        String boa = op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, em(-1), null, dadosOrcamento("Boa"));
        String semHorario = op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(), null, null, null, null, dadosOrcamento("Sem horário"));
        String tipoErrado = op(UUID.randomUUID(), "APAGAR_TUDO", null, null, null, em(-1), null, null);
        for (String ruim : new String[] {semHorario, tipoErrado}) {
            MvcResult r = enviarBrutoLote(APARELHO_A, boa, ruim);
            assertThat(status(r)).isEqualTo(400);
        }
        MvcResult semAparelho = chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/api/sincronizacao/operacoes"), "{\"operacoes\":[" + boa + "]}");
        assertThat(status(semAparelho)).isEqualTo(400);
        assertThat(contar("orcamentos")).isZero();
    }
}
