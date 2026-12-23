package br.com.artevidros.sincronizacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** HU-22 (T016): dados pessoais de clientes não aparecem nos registros durante a sincronização. FR-018. */
@ExtendWith(OutputCaptureExtension.class)
class SemDadoPessoalEmLogTest extends SincronizacaoTesteBase {

    @Test
    void nomeTelefoneEEnderecoFicamForaDoLog(CapturedOutput saida) throws Exception {
        UUID clienteLocal = UUID.randomUUID();
        enviarLote(APARELHO_A,
                op(UUID.randomUUID(), "CRIAR_CLIENTE", clienteLocal.toString(), null, null, em(-3), null,
                        "{\"nome\":\"Zuleica Quaresma\",\"telefone\":\"31988887777\",\"endereco\":\"Travessa Sigilosa, 77\"}"),
                CriarOrcamentoTest.comClienteLocal(op(UUID.randomUUID(), "CRIAR_ORCAMENTO", UUID.randomUUID().toString(),
                        null, null, em(-2), null, corpoOrcamento(null, "Obra Sigilosa", null, umItem())), clienteLocal),
                op(UUID.randomUUID(), "CRIAR_CLIENTE", UUID.randomUUID().toString(), null, null, em(-1), null,
                        "{\"nome\":\"\",\"endereco\":\"Travessa Sigilosa, 77\"}"));
        enviarBrutoLote(APARELHO_A, "{\"chave\":\"quebrada\"}");
        chamar(get("/api/sincronizacao/base"));
        chamar(get("/api/sincronizacao/base").param("desde", "2020-01-01T00:00:00-03:00"));

        assertThat(saida.getAll()).doesNotContain("Zuleica", "Quaresma", "Sigilosa", "31988887777");
    }
}
