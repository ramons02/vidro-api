package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-27 (T011): contrato com contratada, contratante, objeto, valor, prazo e garantia. FR-001, FR-013 e CA-1. */
class GerarContratoTest extends DocumentosTesteBase {

    @Test
    void geraContratoPreenchidoComOsPadroesDoModelo() throws Exception {
        MvcResult r = gerarContratoBruto(orcamentoId, "");
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Contrato gerado.");
        JsonNode c = corpo(r).get("dados");
        assertThat(c.get("contratada").asString()).isEqualTo("Arte Vidros");
        assertThat(c.get("contratante").asString()).isEqualTo("Maria Fernandes");
        assertThat(c.get("contratanteComplemento").isNull()).isTrue();
        assertThat(c.get("titulo").asString()).isEqualTo("Contrato de prestação de serviços");
        assertThat(c.get("valorTotal").decimalValue()).isEqualByComparingTo("4600.00");
        assertThat(c.get("entradaPercentual").decimalValue()).isEqualByComparingTo("50");
        assertThat(c.get("valorEntrada").decimalValue()).isEqualByComparingTo("2300.00");
        assertThat(c.get("valorRestante").decimalValue()).isEqualByComparingTo("2300.00");
        assertThat(c.get("prazoDiasUteis").asInt()).isEqualTo(15);
        assertThat(c.get("garantiaMeses").asInt()).isEqualTo(12);
        assertThat(c.get("numeroOrcamento").asString()).matches("\\d{4}");
        assertThat(c.get("whatsappCliente").asString()).isEqualTo(TELEFONE_E164);
        String texto = c.get("texto").asString();
        assertThat(texto).contains("Objeto: Box de banheiro", "R$ 4.600,00", "50% de entrada (R$ 2.300,00)",
                "restante (R$ 2.300,00)", "15 dias úteis", "12 meses").doesNotContain("{{");
    }

    @Test
    void complementoOpcionalFicaNoContrato() throws Exception {
        JsonNode c = gerarContrato(",\"contratanteComplemento\":\"CPF 000.000.000-00, Rua Exemplo, 10\"");
        assertThat(c.get("contratanteComplemento").asString()).isEqualTo("CPF 000.000.000-00, Rua Exemplo, 10");
        assertThat(ler(jdbc.queryForObject("SELECT contratante_complemento_cif FROM contratos WHERE ativo", String.class)))
                .isEqualTo("CPF 000.000.000-00, Rua Exemplo, 10");
    }

    @Test
    void complementoAcimaDe300Caracteres() throws Exception {
        MvcResult r = gerarContratoBruto(orcamentoId, ",\"contratanteComplemento\":\"" + "a".repeat(301) + "\"");
        assertThat(status(r)).isEqualTo(400);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("O complemento deve ter até 300 caracteres.");
        assertThat(status(gerarContratoBruto(orcamentoId, ",\"contratanteComplemento\":\"" + "a".repeat(300) + "\"")))
                .isEqualTo(201);
    }

    @Test
    void contratadaTrazODocumentoSoQuandoConfigurado() throws Exception {
        // sem a propriedade empresa.documento, só o nome aparece
        assertThat(gerarContrato("").get("contratada").asString()).isEqualTo("Arte Vidros");
    }

    @Test
    void consultaDoContratoVigenteDoOrcamento() throws Exception {
        MvcResult vazio = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/contratos/orcamento/" + orcamentoId));
        assertThat(status(vazio)).isEqualTo(404);
        assertThat(corpo(vazio).get("mensagem").asString()).isEqualTo("Ainda não há contrato para este orçamento.");
        long id = gerarContrato("").get("id").asLong();
        MvcResult ok = chamar(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/api/contratos/orcamento/" + orcamentoId));
        assertThat(status(ok)).isEqualTo(200);
        assertThat(corpo(ok).get("dados").get("id").asLong()).isEqualTo(id);
    }
}
