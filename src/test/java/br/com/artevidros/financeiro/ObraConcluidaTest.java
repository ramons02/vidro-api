package br.com.artevidros.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-19 (T016): obra com entrega assinada mostra a situação e continua aceitando lançamentos. FR-010. */
class ObraConcluidaTest extends FinanceiroTesteBase {

    private void assinarEntrega(long obra) {
        jdbc.update("INSERT INTO entregas_obra (orcamento_id, assinatura_png, usuario_id) VALUES (?, ?, ?)", obra,
                new byte[] {1, 2, 3}, usuarioId());
    }

    private String situacao(long obra) throws Exception {
        for (JsonNode o : corpo(chamar(get("/api/financeiro/obras"))).get("dados")) {
            if (o.get("orcamentoId").asLong() == obra) {
                return o.get("situacao").asString();
            }
        }
        return null;
    }

    @Test
    void entregaAssinadaMarcaConcluidaEAindaAceitaLancamentos() throws Exception {
        long a = obra("3150.00");
        long b = obra("1000.00");
        assertThat(situacao(a)).isEqualTo("EM_ANDAMENTO");
        assinarEntrega(a);
        assertThat(situacao(a)).isEqualTo("CONCLUIDA");
        assertThat(situacao(b)).isEqualTo("EM_ANDAMENTO");
        assertThat(status(lancarBruto(a, "RECEITA", "REALIZADO", hoje().toString(), null, "500.00"))).isEqualTo(201);
        JsonNode det = corpo(chamar(get("/api/financeiro/obras/" + a))).get("dados");
        assertThat(det.get("obra").get("situacao").asString()).isEqualTo("CONCLUIDA");
        assertThat(det.get("totais").get("saldo").asString()).isEqualTo("2650.00");
    }
}
