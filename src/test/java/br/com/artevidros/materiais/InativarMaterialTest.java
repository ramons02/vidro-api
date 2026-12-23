package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** HU-06 (T011): inativar e reativar. FR-009. */
class InativarMaterialTest extends MaterialTesteBase {

    @Test
    void inativoSomeDaListaPadraoEReativarTrazDeVolta() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        MvcResult i = chamar(post("/api/materiais/" + id + "/inativar"));
        assertThat(status(i)).isEqualTo(200);
        assertThat(corpo(i).get("mensagem").asString()).isEqualTo("Material inativado.");
        assertThat(corpo(i).get("dados").get("ativo").asBoolean()).isFalse();
        assertThat(corpo(chamar(get("/api/materiais"))).get("dados")).isEmpty();
        assertThat(corpo(chamar(get("/api/materiais").param("incluirInativos", "true"))).get("dados")).hasSize(1);
        assertThat(status(chamar(post("/api/materiais/" + id + "/inativar")))).isEqualTo(200);
        MvcResult a = chamar(post("/api/materiais/" + id + "/reativar"));
        assertThat(corpo(a).get("mensagem").asString()).isEqualTo("Material reativado.");
        assertThat(corpo(a).get("dados").get("ativo").asBoolean()).isTrue();
        assertThat(corpo(chamar(get("/api/materiais"))).get("dados")).hasSize(1);
    }

    @Test
    void inativarNaoMexeNoPrecoNemNaDataDoPrecoEInexistenteDevolve404() throws Exception {
        long id = cadastrarVidro("Vidro A", "380.00");
        java.time.OffsetDateTime antes = jdbc.queryForObject("SELECT preco_atualizado_em FROM materiais WHERE id = ?",
                java.time.OffsetDateTime.class, id);
        chamar(post("/api/materiais/" + id + "/inativar"));
        assertThat(jdbc.queryForObject("SELECT preco FROM materiais WHERE id = ?", java.math.BigDecimal.class, id))
                .isEqualByComparingTo("380.00");
        assertThat(jdbc.queryForObject("SELECT preco_atualizado_em FROM materiais WHERE id = ?",
                java.time.OffsetDateTime.class, id)).isEqualTo(antes);
        assertThat(status(chamar(post("/api/materiais/999999/inativar")))).isEqualTo(404);
        assertThat(status(chamar(post("/api/materiais/999999/reativar")))).isEqualTo(404);
    }
}
