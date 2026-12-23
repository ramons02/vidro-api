package br.com.artevidros.materiais;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-06 (T006): cadastro. FR-002, FR-004, CA-2. */
class CadastrarMaterialTest extends MaterialTesteBase {

    @Test
    void cadastraCadaCategoriaComSuaUnidade() throws Exception {
        String[][] casos = {{"Vidro A", "VIDRO", "M2", "380.00"}, {"Ferragem UN", "FERRAGEM", "UN", "28"},
                {"Ferragem KIT", "FERRAGEM", "KIT", "99.9"}, {"Ferragem BARRA", "FERRAGEM", "BARRA", "10.05"},
                {"Perfil UN", "PERFIL", "UN", "1"}, {"Perfil KIT", "PERFIL", "KIT", "2"}, {"Perfil BARRA", "PERFIL", "BARRA", "3"},
                {"Acessório UN", "ACESSORIO", "UN", "4"}, {"Acessório KIT", "ACESSORIO", "KIT", "5"},
                {"Acessório BARRA", "ACESSORIO", "BARRA", "6"}};
        for (String[] c : casos) {
            MvcResult r = cadastrarBruto(c[0], c[1], c[2], c[3]);
            assertThat(status(r)).as(c[0]).isEqualTo(201);
            assertThat(r.getResponse().getHeader("Cache-Control")).contains("no-store");
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Material cadastrado.");
            JsonNode m = corpo(r).get("dados");
            assertThat(m.get("categoria").asString()).isEqualTo(c[1]);
            assertThat(m.get("unidade").asString()).isEqualTo(c[2]);
            assertThat(m.get("ativo").asBoolean()).isTrue();
            assertThat(m.get("preco").asString()).isEqualTo(new java.math.BigDecimal(c[3]).setScale(2).toPlainString());
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM materiais", Integer.class)).isEqualTo(10);
    }

    @Test
    void normalizaONomeEGuardaOPrecoExato() throws Exception {
        JsonNode m = cadastrar("  Vidro   Fumê  8mm ", "VIDRO", "M2", "1234.56");
        assertThat(m.get("nome").asString()).isEqualTo("Vidro Fumê 8mm");
        assertThat(m.get("preco").asString()).isEqualTo("1234.56");
        assertThat(jdbc.queryForObject("SELECT nome_busca FROM materiais", String.class)).isEqualTo("vidro fume 8mm");
        assertThat(jdbc.queryForObject("SELECT preco FROM materiais", java.math.BigDecimal.class))
                .isEqualTo(new java.math.BigDecimal("1234.56"));
    }

    @Test
    void aceitaOLimiteDeTamanhoDoNome() throws Exception {
        assertThat(status(cadastrarBruto("n".repeat(120), "PERFIL", "UN", "1"))).isEqualTo(201);
    }
}
