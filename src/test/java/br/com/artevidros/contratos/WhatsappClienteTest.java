package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** HU-27 (T022): telefone só em dígitos, nulo sem telefone e nunca gravado. FR-009 e FR-018. */
class WhatsappClienteTest extends DocumentosTesteBase {

    @Test
    void trazSoDigitosComPrefixoDoPais() throws Exception {
        JsonNode c = gerarContrato("");
        assertThat(c.get("whatsappCliente").asString()).isEqualTo("5531988221010").matches("\\d+");
    }

    @Test
    void semTelefoneFicaNulo() throws Exception {
        jdbc.update("UPDATE clientes SET telefone_cif = NULL, telefone_idx = NULL WHERE id = ?", clienteId);
        assertThat(gerarContrato("").get("whatsappCliente").isNull()).isTrue();
        assertThat(recibo("10.00").get("whatsappCliente").isNull()).isTrue();
    }

    @Test
    void telefoneNaoEGravadoEmNenhumaTabelaDaHu() throws Exception {
        gerarContrato(",\"contratanteComplemento\":\"Rua Exemplo\"");
        recibo("10.00");
        salvarModeloBruto("Texto {{valor}}");
        for (String tabela : List.of("contratos", "recibos", "modelos_contrato")) {
            Integer achados = jdbc.queryForObject("SELECT count(*) FROM " + tabela + " t WHERE t::text LIKE '%31988221010%'",
                    Integer.class);
            assertThat(achados).as(tabela).isZero();
        }
        List<String> colunas = jdbc.queryForList("SELECT column_name FROM information_schema.columns WHERE table_name IN"
                + " ('contratos','recibos','modelos_contrato') AND (column_name LIKE '%telefone%' OR column_name LIKE '%whatsapp%')",
                String.class);
        assertThat(colunas).isEmpty();
    }
}
