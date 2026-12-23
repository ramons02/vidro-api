package br.com.artevidros.orcamentos;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-11 (T015): instalação percentual e validade por orçamento, e os padrões de configuração. FR-007, FR-008, D9. */
class InstalacaoValidadeTest extends OrcamentoTesteBase {
    @Value("${arte-vidros.orcamento.instalacao-padrao-percentual}")
    String instalacaoPadrao;
    @Value("${arte-vidros.orcamento.validade-padrao-dias}")
    int validadePadrao;

    @Test
    void padroesVemDaConfiguracaoEFicamGravadosNoOrcamento() throws Exception {
        assertThat(instalacaoPadrao).isEqualTo("15");
        assertThat(validadePadrao).isEqualTo(15);
        JsonNode o = criarPadrao();
        assertThat(o.get("percentualInstalacao").asString()).isEqualTo("15.00");
        assertThat(o.get("validadeDias").asInt()).isEqualTo(15);
    }

    @Test
    void percentualEValidadePorOrcamento() throws Exception {
        JsonNode o = criar(corpoOrcamento(clienteId, "Box", "\"percentualInstalacao\":\"10.00\",\"validadeDias\":30", umItem()));
        assertThat(o.get("percentualInstalacao").asString()).isEqualTo("10.00");
        assertThat(o.get("validadeDias").asInt()).isEqualTo(30);
        assertThat(o.get("valorInstalacao").asString()).isEqualTo("86.64");
        assertThat(o.get("valorTotal").asString()).isEqualTo("953.04");
    }

    @Test
    void limitesDoPercentual() throws Exception {
        assertThat(corpoPerc("0").get("valorInstalacao").asString()).isEqualTo("0.00");
        assertThat(corpoPerc("0.00").get("valorTotal").asString()).isEqualTo("866.40");
        assertThat(corpoPerc("100").get("valorTotal").asString()).isEqualTo("1732.80");
        assertThat(corpoPerc("12.5").get("percentualInstalacao").asString()).isEqualTo("12.50");
        for (String ruim : new String[] {"-0.01", "100.01", "101", "abc", "12.345", ""}) {
            MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", "\"percentualInstalacao\":\"" + ruim + "\"", umItem()));
            assertThat(status(r)).as(ruim).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe a instalação de 0 a 100%.");
        }
    }

    @Test
    void limitesDaValidade() throws Exception {
        for (int ok : new int[] {1, 90}) {
            assertThat(status(criarBruto(corpoOrcamento(clienteId, "Box", "\"validadeDias\":" + ok, umItem())))).isEqualTo(201);
        }
        for (String ruim : new String[] {"0", "91", "-1", "\"x\"", "7.5"}) {
            MvcResult r = criarBruto(corpoOrcamento(clienteId, "Box", "\"validadeDias\":" + ruim, umItem()));
            assertThat(status(r)).as(ruim).isEqualTo(400);
        }
    }

    private JsonNode corpoPerc(String percentual) throws Exception {
        return criar(corpoOrcamento(clienteId, "Box", "\"percentualInstalacao\":\"" + percentual + "\"", item(vidroId, "120.0", "190.0", 1)));
    }
}
