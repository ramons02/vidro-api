package br.com.artevidros.planocorte;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.propostas.PropostaTesteBase;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * Base dos testes do plano de corte (HU-17): linha Suprema 25, orçamento Aprovado com a janela de 4 folhas 200 x 120
 * (vetor de referência), parâmetros restaurados ao fim de cada teste.
 */
public abstract class PlanoCorteTesteBase extends PropostaTesteBase {

    @AfterEach
    void restaurarParametros() {
        jdbc.update("UPDATE parametros_producao SET comprimento_barra_cm = 600.0, perda_serra_cm = 0.3 WHERE id = 1");
    }

    /** Cria o orçamento, envia e aprova. */
    protected long aprovado(String... itens) throws Exception {
        long id = criar(corpoOrcamento(clienteId, "Janela da sala", null, itens)).get("id").asLong();
        enviar(id);
        chamar(post("/api/orcamentos/" + id + "/aprovar"));
        return id;
    }

    protected long aprovadoReferencia() throws Exception {
        return aprovado(itemV1());
    }

    protected List<Long> itensDe(long orcamentoId) {
        return jdbc.queryForList("SELECT id FROM orcamento_itens WHERE orcamento_id = ? ORDER BY posicao", Long.class,
                orcamentoId);
    }

    protected MvcResult planoBruto(long id) throws Exception {
        return chamar(get("/api/plano-corte/" + id));
    }

    protected JsonNode plano(long id) throws Exception {
        return corpo(planoBruto(id)).get("dados");
    }

    protected MvcResult pdfPlanoBruto(long id) throws Exception {
        return chamar(post("/api/plano-corte/" + id + "/pdf"));
    }

    protected MvcResult enviarPlanoBruto(long id) throws Exception {
        return chamar(post("/api/plano-corte/" + id + "/envios"));
    }

    protected MvcResult salvarParametrosBruto(String barra, String serra) throws Exception {
        return chamarJson(put("/api/parametros-producao"),
                "{\"comprimentoBarraCm\":\"" + barra + "\",\"perdaSerraCm\":\"" + serra + "\"}");
    }

    protected static JsonNode grupo(JsonNode plano, String perfil, String cor) {
        for (JsonNode g : plano.get("grupos")) {
            if (g.get("perfil").asString().equals(perfil) && g.get("cor").asString().equals(cor)) {
                return g;
            }
        }
        return null;
    }
}
