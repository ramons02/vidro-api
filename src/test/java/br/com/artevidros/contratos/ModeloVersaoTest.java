package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-27 (T010): versionamento do modelo. FR-010, FR-012 e CA-5. */
class ModeloVersaoTest extends DocumentosTesteBase {

    @Test
    void modeloInicialEExemploComAsQuatroClausulas() throws Exception {
        MvcResult r = modeloBruto();
        assertThat(status(r)).isEqualTo(200);
        JsonNode m = corpo(r).get("dados");
        assertThat(m.get("versao").asInt()).isEqualTo(1);
        assertThat(m.get("exemplo").asBoolean()).isTrue();
        assertThat(m.get("entradaPercentual").decimalValue()).isEqualByComparingTo("50");
        assertThat(m.get("prazoDiasUteis").asInt()).isEqualTo(15);
        assertThat(m.get("garantiaMeses").asInt()).isEqualTo(12);
        assertThat(m.get("texto").asString()).contains("1. Objeto: {{objeto}}", "2. Valor:", "3. Prazo:", "4. Garantia:");
        assertThat(m.get("camposPermitidos")).hasSize(11);
    }

    @Test
    void salvarCriaNovaVersaoEInativaAAnterior() throws Exception {
        MvcResult r = salvarModeloBruto("Cláusula única: {{objeto}}");
        assertThat(status(r)).isEqualTo(200);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Modelo salvo. Os próximos contratos usarão o texto novo.");
        JsonNode m = corpo(r).get("dados");
        assertThat(m.get("versao").asInt()).isEqualTo(2);
        assertThat(m.get("exemplo").asBoolean()).isFalse();
        assertThat(corpo(modeloBruto()).get("dados").get("texto").asString()).isEqualTo("Cláusula única: {{objeto}}");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM modelos_contrato WHERE ativo", Integer.class)).isEqualTo(1);

        salvarModeloBruto("Outra: {{valor}}");
        assertThat(jdbc.queryForObject("SELECT max(versao) FROM modelos_contrato", Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM modelos_contrato WHERE ativo", Integer.class)).isEqualTo(1);
        assertThat(corpo(modeloBruto()).get("dados").get("versao").asInt()).isEqualTo(3);
    }

    @Test
    void usuarioQueSalvouFicaRegistrado() throws Exception {
        salvarModeloBruto("Texto {{valor}}");
        assertThat(jdbc.queryForObject("SELECT usuario_id FROM modelos_contrato WHERE versao = 2", Long.class)).isNotNull();
    }
}
