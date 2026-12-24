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
        jdbc.update("UPDATE clientes SET telefone = '31977665544', email = 'zuleica@exemplo.com.br', telefone_cif = NULL, email_cif = NULL WHERE id = ?", c);
        jdbc.update("INSERT INTO orcamentos (id_local, cliente_id, descricao, status, valor_total)"
                + " VALUES (gen_random_uuid(), ?, 'Cobertura Sigilosa', 'RASCUNHO', 98765.43)", c);
        chamarJson(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/agendamentos"),
                corpoAg("MEDICAO", c, null, "2026-12-24", "14:00", "Travessa Sigilosa, 77", null));
        String resposta = chamar(get("/api/inicio")).getResponse().getContentAsString();
        assertThat(resposta).contains("Zuleica Quaresma").doesNotContain("31977665544", "Travessa", "zuleica@", "senha",
                "telefone", "endereco", "email");
        assertThat(saida.getAll()).doesNotContain("Zuleica", "Sigilosa", "98765", "31977665544");
    }
}
