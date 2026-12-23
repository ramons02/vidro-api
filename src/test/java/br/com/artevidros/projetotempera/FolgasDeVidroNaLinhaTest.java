package br.com.artevidros.projetotempera;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import br.com.artevidros.compartilhado.AdminIntegracaoBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-16 (T004): folgas de vidro na configuração de linhas. FR-004 e CA do cenário 4. */
class FolgasDeVidroNaLinhaTest extends AdminIntegracaoBase {

    @BeforeEach
    void limpar() {
        jdbc.update("DELETE FROM linhas_aluminio");
    }

    private static String corpo(String nome, String extras) {
        return "{\"nome\":\"" + nome + "\",\"precoMetro\":\"38.00\",\"trespasseCm\":\"3.0\",\"descontoAlturaCm\":\"4.0\""
                + extras + "}";
    }

    @Test
    void cadastraEDevolveAsFolgas() throws Exception {
        MvcResult r = chamarJson(post("/api/linhas-aluminio"),
                corpo("Suprema 25", ",\"descontoVidroLarguraCm\":\"6.0\",\"descontoVidroAlturaCm\":\"7,5\""));
        assertThat(status(r)).isEqualTo(201);
        JsonNode l = corpo(r).get("dados");
        assertThat(l.get("descontoVidroLarguraCm").asString()).isEqualTo("6.0");
        assertThat(l.get("descontoVidroAlturaCm").asString()).isEqualTo("7.5");
        JsonNode lida = corpo(chamar(get("/api/linhas-aluminio/" + l.get("id").asLong()))).get("dados");
        assertThat(lida.get("descontoVidroAlturaCm").asString()).isEqualTo("7.5");
    }

    @Test
    void semFolgasFicamNulas() throws Exception {
        JsonNode l = corpo(chamarJson(post("/api/linhas-aluminio"), corpo("Gold 30", ""))).get("dados");
        assertThat(l.get("descontoVidroLarguraCm").isNull()).isTrue();
        assertThat(l.get("descontoVidroAlturaCm").isNull()).isTrue();
    }

    @Test
    void edicaoAlteraEPodeLimpar() throws Exception {
        long id = corpo(chamarJson(post("/api/linhas-aluminio"), corpo("Gold 30", ""))).get("dados").get("id").asLong();
        MvcResult r = chamarJson(put("/api/linhas-aluminio/" + id),
                corpo("Gold 30", ",\"descontoVidroLarguraCm\":\"5.0\",\"descontoVidroAlturaCm\":\"6.0\""));
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("dados").get("descontoVidroLarguraCm").asString()).isEqualTo("5.0");
        MvcResult limpa = chamarJson(put("/api/linhas-aluminio/" + id), corpo("Gold 30", ""));
        assertThat(corpo(limpa).get("dados").get("descontoVidroLarguraCm").isNull()).isTrue();
    }

    @Test
    void negativoRecebe400ComAMensagemDaSpec() throws Exception {
        MvcResult r = chamarJson(post("/api/linhas-aluminio"), corpo("Gold 30", ",\"descontoVidroLarguraCm\":\"-1.0\""));
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O desconto de vidro não pode ser negativo.");
        assertThat(status(chamarJson(post("/api/linhas-aluminio"),
                corpo("Gold 31", ",\"descontoVidroAlturaCm\":\"-0.1\"")))).isEqualTo(400);
    }

    @Test
    void duasCasasOuTextoRecebem400() throws Exception {
        assertThat(status(chamarJson(post("/api/linhas-aluminio"), corpo("A", ",\"descontoVidroLarguraCm\":\"6.25\""))))
                .isEqualTo(400);
        assertThat(status(chamarJson(post("/api/linhas-aluminio"), corpo("B", ",\"descontoVidroLarguraCm\":\"abc\""))))
                .isEqualTo(400);
        assertThat(status(chamarJson(post("/api/linhas-aluminio"), corpo("C", ",\"descontoVidroLarguraCm\":\"100.0\""))))
                .isEqualTo(400);
    }
}
