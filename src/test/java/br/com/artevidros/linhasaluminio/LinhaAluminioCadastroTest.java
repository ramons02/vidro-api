package br.com.artevidros.linhasaluminio;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-07 (T004 e T005): cadastro, valores idênticos na leitura e nome único. FR-002, FR-003, FR-005, CA-2, SC-004. */
class LinhaAluminioCadastroTest extends LinhaTesteBase {

    @Test
    void cadastraEDevolveOsValoresSemPerda() throws Exception {
        MvcResult r = cadastrarBruto("  Suprema   25 ", "38.00", "3.5", "4.0");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Linha cadastrada.");
        JsonNode l = corpo(r).get("dados");
        assertThat(l.get("nome").asString()).isEqualTo("Suprema 25");
        assertThat(l.get("precoMetro").asString()).isEqualTo("38.00");
        assertThat(l.get("trespasseCm").asString()).isEqualTo("3.5");
        assertThat(l.get("descontoAlturaCm").asString()).isEqualTo("4.0");
        assertThat(l.get("ativo").asBoolean()).isTrue();
        assertThat(l.get("dataHoraCriacao").asString()).isNotBlank();
        assertThat(l.get("dataHoraAtualizacao").asString()).isNotBlank();
        assertThat(jdbc.queryForObject("SELECT preco_metro FROM linhas_aluminio", java.math.BigDecimal.class))
                .isEqualTo(new java.math.BigDecimal("38.00"));
    }

    @Test
    void completaAEscalaDosValoresInteirosEAceitaVirgula() throws Exception {
        JsonNode l = cadastrar("Gold 30", "38,5", "3", "0");
        assertThat(l.get("precoMetro").asString()).isEqualTo("38.50");
        assertThat(l.get("trespasseCm").asString()).isEqualTo("3.0");
        assertThat(l.get("descontoAlturaCm").asString()).isEqualTo("0.0");
    }

    @Test
    void erroPorCampoComStatus400() throws Exception {
        MvcResult r = cadastrarBruto("", "0", "-1", "-2");
        assertThat(status(r)).isEqualTo(400);
        JsonNode erros = corpo(r).get("erros");
        assertThat(erros).hasSize(4);
        assertThat(erros.get(0).get("campo").asString()).isEqualTo("nome");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM linhas_aluminio", Integer.class)).isZero();
    }

    @Test
    void nomeRepetidoRecusadoSemDiferenciarCaixaInclusiveInativa() throws Exception {
        long id = cadastrar("Suprema 25", "38", "3", "4").get("id").asLong();
        for (String n : new String[] {"suprema 25", "SUPREMA 25", " Suprema 25 "}) {
            MvcResult r = cadastrarBruto(n, "1", "1", "1");
            assertThat(status(r)).as(n).isEqualTo(422);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Já existe uma linha com esse nome.");
        }
        jdbc.update("UPDATE linhas_aluminio SET ativo = false WHERE id = ?", id);
        assertThat(status(cadastrarBruto("suprema 25", "1", "1", "1"))).isEqualTo(422);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM linhas_aluminio", Integer.class)).isEqualTo(1);
    }

    @Test
    void bancoGuardaExatamenteOQueSeLe() throws Exception {
        cadastrar("Linha 32 Pesada", "99999.99", "99.9", "99.9");
        var linha = jdbc.queryForMap("SELECT preco_metro, trespasse_cm, desconto_altura_cm FROM linhas_aluminio");
        assertThat(linha.get("preco_metro")).isEqualTo(new java.math.BigDecimal("99999.99"));
        assertThat(linha.get("trespasse_cm")).isEqualTo(new java.math.BigDecimal("99.9"));
        assertThat(linha.get("desconto_altura_cm")).isEqualTo(new java.math.BigDecimal("99.9"));
    }
}
