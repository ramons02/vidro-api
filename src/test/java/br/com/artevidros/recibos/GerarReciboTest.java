package br.com.artevidros.recibos;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.artevidros.contratos.DocumentosTesteBase;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** HU-27 (T017): recibo numerado com cliente, valor, data e referência. FR-005, FR-002 e CA-2. */
class GerarReciboTest extends DocumentosTesteBase {

    @Test
    void geraReciboComNumeroSequencial() throws Exception {
        String hoje = LocalDate.now().toString();
        MvcResult r = reciboBruto(orcamentoId, "2300.00", "Entrada de 50%", hoje);
        assertThat(status(r)).isEqualTo(201);
        assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Recibo gerado.");
        JsonNode a = corpo(r).get("dados");
        assertThat(a.get("numero").asInt()).isPositive();
        assertThat(a.get("orcamentoId").asLong()).isEqualTo(orcamentoId);
        assertThat(a.get("numeroOrcamento").asString()).matches("\\d{4}");
        assertThat(a.get("clienteNome").asString()).isEqualTo("Maria Fernandes");
        assertThat(a.get("valor").decimalValue()).isEqualByComparingTo("2300.00");
        assertThat(a.get("referencia").asString()).isEqualTo("Entrada de 50%");
        assertThat(a.get("dataRecebimento").asString()).isEqualTo(hoje);
        assertThat(a.get("ativo").asBoolean()).isTrue();
        assertThat(a.get("whatsappCliente").asString()).isEqualTo(TELEFONE_E164);

        JsonNode b = corpo(reciboBruto(orcamentoId, "100.00", "Parcela", hoje)).get("dados");
        assertThat(b.get("numero").asInt()).isEqualTo(a.get("numero").asInt() + 1);
    }

    @Test
    void soAprovadoGeraRecibo() throws Exception {
        MvcResult r = reciboBruto(orcamentoMisto(), "10.00", "Entrada", LocalDate.now().toString());
        assertThat(status(r)).isEqualTo(422);
        assertThat(corpo(r).get("mensagem").asString())
                .isEqualTo("Contrato e recibo só podem ser gerados para orçamento aprovado.");
        assertThat(status(reciboBruto(999999L, "10.00", "Entrada", LocalDate.now().toString()))).isEqualTo(404);
    }

    @Test
    void validacoesDosCampos() throws Exception {
        String hoje = LocalDate.now().toString();
        for (String v : new String[] {"0", "-5.00", "null"}) {
            MvcResult r = reciboBruto(orcamentoId, v, "Entrada", hoje);
            assertThat(status(r)).as(v).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe um valor maior que zero.");
        }
        for (String ref : new String[] {"", "   ", "a".repeat(201)}) {
            MvcResult r = reciboBruto(orcamentoId, "10.00", ref, hoje);
            assertThat(status(r)).isEqualTo(400);
            assertThat(corpo(r).get("mensagem").asString()).isEqualTo("Informe a referência do pagamento (até 200 caracteres).");
        }
        MvcResult futura = reciboBruto(orcamentoId, "10.00", "Entrada", LocalDate.now().plusDays(2).toString());
        assertThat(status(futura)).isEqualTo(400);
        assertThat(corpo(futura).get("mensagem").asString()).isEqualTo("A data não pode ser futura.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM recibos", Integer.class)).isZero();
    }

    @Test
    void valorComMaisDeDuasCasasArredondaMeioParaCima() throws Exception {
        JsonNode a = recibo("10.005");
        assertThat(a.get("valor").decimalValue()).isEqualByComparingTo("10.01");
    }
}
