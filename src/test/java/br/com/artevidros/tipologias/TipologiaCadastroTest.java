package br.com.artevidros.tipologias;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-09 (T006): POST. FR-011, FR-012, FR-014 e CA-7. */
class TipologiaCadastroTest extends TipologiaTesteBase {

    @Test
    void vidroDescartaCamposDeAluminioEGravaComoPropria() throws Exception {
        long linha = inserirLinha("Linha Cad", true);
        MvcResult r = cadastrar(corpo("  Janela   veneziana 3 folhas ", "VIDRO_TEMPERADO", 3, "JANELA", linha, "3,0",
                "4,0", true));
        assertThat(status(r)).isEqualTo(201);
        JsonNode j = corpo(r);
        assertThat(j.get("mensagem").asString()).isEqualTo("Tipologia cadastrada.");
        JsonNode t = j.get("dados");
        assertThat(t.get("nome").asString()).isEqualTo("Janela veneziana 3 folhas");
        assertThat(t.get("propria").asBoolean()).isTrue();
        assertThat(t.get("ativo").asBoolean()).isTrue();
        assertThat(t.get("categoria").asString()).isEqualTo("VIDRO_TEMPERADO");
        assertThat(t.get("folhas").asInt()).isEqualTo(3);
        assertThat(t.get("modelo").asString()).isEqualTo("JANELA");
        assertThat(t.get("linhaAluminioId").isNull()).isTrue();
        assertThat(t.get("trespasseCm").isNull()).isTrue();
        assertThat(t.get("descontoAlturaCm").isNull()).isTrue();
        assertThat(t.get("meiaEsquadria").isNull()).isTrue();
        long id = t.get("id").asLong();
        assertThat(jdbc.queryForObject("SELECT linha_aluminio_id IS NULL AND trespasse_cm IS NULL"
                + " AND desconto_altura_cm IS NULL AND meia_esquadria IS NULL FROM tipologias WHERE id = ?",
                Boolean.class, id)).isTrue();
    }

    @Test
    void aluminioGravaOsValoresInformados() throws Exception {
        long linha = inserirLinha("Linha Cad", true);
        JsonNode t = corpo(cadastrar(corpo("Minha janela", "ALUMINIO", 4, "JANELA", linha, "3,5", "4.5", false)))
                .get("dados");
        assertThat(t.get("linhaAluminioId").asLong()).isEqualTo(linha);
        assertThat(t.get("linhaAluminioNome").asString()).isEqualTo("Linha Cad");
        assertThat(t.get("trespasseCm").asString()).isEqualTo("3.5");
        assertThat(t.get("descontoAlturaCm").asString()).isEqualTo("4.5");
        assertThat(t.get("meiaEsquadria").asBoolean()).isFalse();
    }

    @Test
    void aluminioCopiaTrespasseEDescontoDaLinhaEAssumeMeiaEsquadria() throws Exception {
        long linha = inserirLinha("Linha Cad", true);
        JsonNode t = corpo(cadastrar(corpo("Janela padrao", "ALUMINIO", 2, "JANELA", linha, null, null, null)))
                .get("dados");
        assertThat(t.get("trespasseCm").asString()).isEqualTo("3.0");
        assertThat(t.get("descontoAlturaCm").asString()).isEqualTo("4.0");
        assertThat(t.get("meiaEsquadria").asBoolean()).isTrue();
    }

    @Test
    void aluminioCopiaSoOQueFaltou() throws Exception {
        long linha = inserirLinha("Linha Cad", true);
        JsonNode t = corpo(cadastrar(corpo("Janela parcial", "ALUMINIO", 2, "JANELA", linha, "5", null, true)))
                .get("dados");
        assertThat(t.get("trespasseCm").asString()).isEqualTo("5.0");
        assertThat(t.get("descontoAlturaCm").asString()).isEqualTo("4.0");
    }

    @Test
    void proprioNoCorpoEIgnorado() throws Exception {
        String corpo = corpo("Tentativa", "VIDRO_COMUM", 1, "VIDRO_FIXO", null, null, null, null);
        corpo = corpo.substring(0, corpo.length() - 1) + ",\"propria\":false,\"id\":1,\"ativo\":false}";
        JsonNode t = corpo(cadastrar(corpo)).get("dados");
        assertThat(t.get("propria").asBoolean()).isTrue();
        assertThat(t.get("ativo").asBoolean()).isTrue();
        assertThat(t.get("id").asLong()).isNotEqualTo(1L);
    }

    @Test
    void aparecePrimeiroNaListagem() throws Exception {
        cadastrar(corpo("Nova minha", "VIDRO_COMUM", 1, "VIDRO_FIXO", null, null, null, null));
        JsonNode lista = corpo(chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/tipologias"))).get("dados");
        assertThat(lista.get(0).get("nome").asString()).isEqualTo("Nova minha");
        assertThat(lista.get(0).get("propria").asBoolean()).isTrue();
        assertThat(lista).hasSize(13);
    }
}
