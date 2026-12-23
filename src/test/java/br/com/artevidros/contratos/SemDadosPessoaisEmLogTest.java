package br.com.artevidros.contratos;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** HU-27 (T023): nome, telefone, complemento e texto dos documentos não aparecem nos registros. FR-018. */
@ExtendWith(OutputCaptureExtension.class)
class SemDadosPessoaisEmLogTest extends DocumentosTesteBase {

    @Test
    void nenhumDadoPessoalVaiParaOLog(CapturedOutput saida) throws Exception {
        long id = gerarContrato(",\"contratanteComplemento\":\"Complemento Sigiloso 123\"").get("id").asLong();
        long rec = recibo("10.00").get("id").asLong();
        pdfContratoBruto(id);
        pdfReciboBruto(rec);
        reciboBruto(orcamentoId, "99999.00", "Referencia Sigilosa", LocalDate.now().toString());
        gerarContratoBruto(orcamentoId, ",\"entradaPercentual\":900,\"contratanteComplemento\":\"Complemento Sigiloso 123\"");
        salvarModeloBruto("Texto Sigiloso do Modelo {{xyz}}");
        String log = saida.getAll();
        for (String proibido : new String[] {"Maria Fernandes", "31988221010", "5531988221010", "Complemento Sigiloso",
                "Referencia Sigilosa", "Texto Sigiloso", "Objeto: Box de banheiro", "maria@exemplo.com.br"}) {
            assertThat(log).as(proibido).doesNotContain(proibido);
        }
    }
}
