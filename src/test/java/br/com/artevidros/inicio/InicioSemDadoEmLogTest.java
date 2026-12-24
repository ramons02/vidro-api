package br.com.artevidros.inicio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** HU-23 (T009): nada de cliente, descrição ou valor em log; resposta sem telefone nem endereço. FR-014, SC-007. */
@ExtendWith(OutputCaptureExtension.class)
class InicioSemDadoEmLogTest extends InicioTesteBase {

    @Test
    void naoVazaDadosNemNoLogNemNaResposta(CapturedOutput saida) throws Exception {
        long c = cadastrarCliente("Zuleica Quaresma");
        jdbc.update("UPDATE clientes SET telefone_cif = ?, email_cif = ? WHERE id = ?", cif("31977665544"), cif("zuleica@exemplo.com.br"), c);
        jdbc.update("INSERT INTO orcamentos (id_local, cliente_id, descricao_cif, status, valor_total)"
                + " VALUES (gen_random_uuid(), ?, ?, 'RASCUNHO', 98765.43)", c, cif("Cobertura Sigilosa"));
        chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/agendamentos"),
                corpoAg("MEDICAO", c, null, "2026-12-24", "14:00", "Travessa Sigilosa, 77", null));
        String resposta = chamar(get("/api/inicio")).getResponse().getContentAsString();
        assertThat(resposta).contains("Zuleica Quaresma").doesNotContain("31977665544", "Travessa", "zuleica@", "senha",
                "telefone", "endereco", "email");
        assertThat(saida.getAll()).doesNotContain("Zuleica", "Sigilosa", "98765", "31977665544");
    }
}
