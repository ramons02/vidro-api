package br.com.artevidros.faturamento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-31: vigência por limite e data de abertura parametrizadas. FR-005, FR-010, FR-011. */
class FaturamentoParametrosTest extends FaturamentoTesteBase {

    private MvcResult limite(int ano, String valor, String vigencia) throws Exception {
        return chamarJson(put("/api/faturamento/limites/" + ano),
                "{\"valor\":\"" + valor + "\"" + (vigencia == null ? "" : ",\"vigenciaInicio\":\"" + vigencia + "\"") + "}");
    }

    @Test
    void limiteSemVigenciaValeDesdeOPrimeiroDiaDoAno() throws Exception {
        JsonNode d = faturamento("?ano=2027");
        assertThat(d.get("limite").asString()).isEqualTo("110000.00");
        assertThat(d.get("limiteHerdadoDe").isNull()).isTrue();
        assertThat(d.get("vigenciaInicio").isNull()).isTrue();
    }

    @Test
    void limiteComVigenciaFuturaAindaNaoValeEUsaOAnoAnterior() throws Exception {
        assertThat(status(limite(2027, "110000.00", "2027-06-01"))).isEqualTo(200);
        JsonNode d = faturamento("?ano=2027");
        assertThat(d.get("limite").asString()).isEqualTo("81000.00");
        assertThat(d.get("limiteHerdadoDe").asInt()).isEqualTo(2026);
    }

    @Test
    void limiteComVigenciaPassaAValerNaData() throws Exception {
        limite(2027, "110000.00", "2027-06-01");
        fixar(LocalDateTime.of(2027, 5, 31, 10, 0));
        assertThat(faturamento("").get("limite").asString()).isEqualTo("81000.00");
        fixar(LocalDateTime.of(2027, 6, 1, 10, 0));
        JsonNode d = faturamento("");
        assertThat(d.get("limite").asString()).isEqualTo("110000.00");
        assertThat(d.get("vigenciaInicio").asString()).isEqualTo("2027-06-01");
        assertThat(d.get("limiteHerdadoDe").isNull()).isTrue();
    }

    @Test
    void anoPassadoUsaOLimiteVigenteAoFimDoAno() throws Exception {
        limite(2026, "90000.00", "2026-07-01");
        fixar(LocalDateTime.of(2027, 3, 1, 10, 0));
        assertThat(faturamento("?ano=2026").get("limite").asString()).isEqualTo("90000.00");
    }

    @Test
    void vigenciaForaDoAnoOuInvalidaDevolve400() throws Exception {
        MvcResult r = limite(2027, "110000.00", "2028-01-01");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("A vigência deve estar dentro do ano do limite.");
        assertThat(status(limite(2027, "110000.00", "abc"))).isEqualTo(400);
    }

    @Test
    void salvarLimiteSemVigenciaLimpaAVigenciaAnterior() throws Exception {
        limite(2027, "110000.00", "2027-06-01");
        limite(2027, "111000.00", null);
        JsonNode d = faturamento("?ano=2027");
        assertThat(d.get("limite").asString()).isEqualTo("111000.00");
        assertThat(d.get("vigenciaInicio").isNull()).isTrue();
    }

    @Test
    void semAberturaConfiguradaOLimiteEhCheio() throws Exception {
        JsonNode c = corpo(chamar(get("/api/faturamento/configuracao"))).get("dados");
        assertThat(c.get("dataAbertura").isNull()).isTrue();
        JsonNode d = faturamento("");
        assertThat(d.get("limite").asString()).isEqualTo("81000.00");
        assertThat(d.get("mesesProporcionais").isNull()).isTrue();
    }

    @Test
    void aberturaNoAnoTornaOLimiteProporcional() throws Exception {
        MvcResult r = chamarJson(put("/api/faturamento/configuracao"), "{\"dataAbertura\":\"2026-05-10\"}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Configuração salva.");
        assertThat(corpo(chamar(get("/api/faturamento/configuracao"))).get("dados").get("dataAbertura").asString()).isEqualTo("2026-05-10");
        recebido("43200.00", "2026-06-01");
        JsonNode d = faturamento("");
        assertThat(d.get("limiteAnual").asString()).isEqualTo("81000.00");
        assertThat(d.get("limite").asString()).isEqualTo("54000.00");
        assertThat(d.get("mesesProporcionais").asInt()).isEqualTo(8);
        assertThat(d.get("percentual").asString()).isEqualTo("80.0");
        assertThat(d.get("aviso").asString()).isEqualTo("ATENCAO");
        // outro ano não é proporcional
        assertThat(faturamento("?ano=2027").get("limite").asString()).isEqualTo("110000.00");
    }

    @Test
    void aberturaEmJaneiroNaoReduzOLimite() throws Exception {
        chamarJson(put("/api/faturamento/configuracao"), "{\"dataAbertura\":\"2026-01-20\"}");
        JsonNode d = faturamento("");
        assertThat(d.get("limite").asString()).isEqualTo("81000.00");
        assertThat(d.get("mesesProporcionais").isNull()).isTrue();
    }

    @Test
    void limparAAberturaVoltaAoLimiteCheio() throws Exception {
        chamarJson(put("/api/faturamento/configuracao"), "{\"dataAbertura\":\"2026-05-10\"}");
        assertThat(status(chamarJson(put("/api/faturamento/configuracao"), "{\"dataAbertura\":null}"))).isEqualTo(200);
        assertThat(faturamento("").get("limite").asString()).isEqualTo("81000.00");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM configuracao_mei", Integer.class)).isEqualTo(1);
    }

    @Test
    void aberturaInvalidaDevolve400() throws Exception {
        MvcResult r = chamarJson(put("/api/faturamento/configuracao"), "{\"dataAbertura\":\"1990-01-01\"}");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe uma data de abertura válida.");
        assertThat(status(chamarJson(put("/api/faturamento/configuracao"), "{\"dataAbertura\":\"xx\"}"))).isEqualTo(400);
    }

    @Test
    void configuracaoSoParaAdministrador() throws Exception {
        assertThat(mvc.perform(get("/api/faturamento/configuracao")).andReturn().getResponse().getStatus()).isIn(401, 403);
    }
}
